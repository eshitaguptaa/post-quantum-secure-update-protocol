'use client';

import { useState } from 'react';
import { flushSync } from 'react-dom';
import { CommandCenter } from '@/components/CommandCenter';
import { TargetDevice } from '@/components/TargetDevice';
import { UpdateResult, StepStatus } from '@/types';

const API_BASE = process.env.NEXT_PUBLIC_API_URL || 'http://localhost:8081';
const STEP_COUNT = 4;

type UpdateEndpoint = 'deploy' | 'rollback-attack' | 'mitm-attack' | 'replay-attack';

const delay = (ms: number) => new Promise((resolve) => setTimeout(resolve, ms));

const fallbackSteps = {
  deploy: {
    success: true,
    version: '2.0',
    steps: [
      { name: 'Kyber Key Decapsulation', status: 'success' as const },
      { name: 'AES-256 Payload Decryption', status: 'success' as const },
      { name: 'Dilithium Signature Verification', status: 'success' as const },
      { name: 'SHA-3 Hash Chain Validation (Rollback Check)', status: 'success' as const },
    ],
  },
  'rollback-attack': {
    success: false,
    errorMessage: 'Backend offline — showing simulated rollback rejection.',
    steps: [
      { name: 'Kyber Key Decapsulation', status: 'success' as const },
      { name: 'AES-256 Payload Decryption', status: 'success' as const },
      { name: 'Dilithium Signature Verification', status: 'success' as const },
      { name: 'SHA-3 Hash Chain Validation (Rollback Check)', status: 'failed' as const, message: 'Hash mismatch' },
    ],
  },
  'mitm-attack': {
    success: false,
    errorMessage: 'Backend offline — simulated MITM (decrypt/signature would fail).',
    steps: [
      { name: 'Kyber Key Decapsulation', status: 'success' as const },
      { name: 'AES-256 Payload Decryption', status: 'failed' as const, message: 'Tag mismatch' },
      { name: 'Dilithium Signature Verification', status: 'pending' as const },
      { name: 'SHA-3 Hash Chain Validation (Rollback Check)', status: 'pending' as const },
    ],
  },
  'replay-attack': {
    success: false,
    errorMessage: 'Backend offline — simulated replay (hash chain would fail).',
    steps: [
      { name: 'Kyber Key Decapsulation', status: 'success' as const },
      { name: 'AES-256 Payload Decryption', status: 'success' as const },
      { name: 'Dilithium Signature Verification', status: 'success' as const },
      { name: 'SHA-3 Hash Chain Validation (Rollback Check)', status: 'failed' as const, message: 'Hash mismatch' },
    ],
  },
};

export default function DashboardPage() {
  const [updateResult, setUpdateResult] = useState<UpdateResult | null>(null);
  const [loading, setLoading] = useState(false);
  const [stepStatuses, setStepStatuses] = useState<StepStatus[]>(
    Array(STEP_COUNT).fill('idle')
  );
  const [resetKey, setResetKey] = useState(0);

  const resetAndAnimateSteps = async (
    endpoint: UpdateEndpoint
  ): Promise<UpdateResult | null> => {
    setStepStatuses(Array(STEP_COUNT).fill('idle'));
    const url = `${API_BASE}/api/update/${endpoint}`;
    let data: UpdateResult | null = null;
    try {
      const res = await fetch(url, { method: 'POST' });
      if (!res.ok) {
        throw new Error(`HTTP ${res.status}`);
      }
      const text = await res.text();
      data = text ? JSON.parse(text) : null;
    } catch (e) {
      const msg =
        e instanceof Error ? e.message : typeof e === 'string' ? e : 'Unknown error';
      data = {
        ...(fallbackSteps[endpoint] as UpdateResult),
        errorMessage:
          (fallbackSteps[endpoint] as UpdateResult).errorMessage ??
          `Could not reach backend at ${url}`,
        consoleLogs: [
          '[DASHBOARD] Backend request failed. Showing fallback simulation.',
          `[DASHBOARD] URL: ${url}`,
          `[DASHBOARD] Error: ${msg}`,
          '',
          'If your backend is running, check:',
          '- Spring Boot is on http://localhost:8081',
          '- You started the dashboard from the dashboard/ folder (http://localhost:3000)',
          '- Browser console for network/CORS errors',
        ],
      };
    }

    for (let i = 0; i < STEP_COUNT; i++) {
      setStepStatuses((prev) => {
        const next = [...prev];
        next[i] = 'loading';
        return next;
      });
      await delay(500);

      const stepStatus = data?.steps?.[i]?.status;
      const stepStatusMap: StepStatus =
        stepStatus === 'failed' ? 'error' : stepStatus === 'success' ? 'success' : 'idle';
      setStepStatuses((prev) => {
        const next = [...prev];
        next[i] = stepStatusMap;
        return next;
      });
      await delay(1000);
    }

    return data;
  };

  const resetAllState = () => {
    setUpdateResult(null);
    setStepStatuses(Array(STEP_COUNT).fill('idle'));
    setResetKey((k) => k + 1);
    setLoading(true);
  };

  const runFlow = async (endpoint: UpdateEndpoint) => {
    flushSync(() => resetAllState());
    const data = await resetAndAnimateSteps(endpoint);
    setUpdateResult(data);
    setLoading(false);
  };

  return (
    <div className="min-h-screen bg-slate-950 text-slate-200">
      <header className="border-b border-slate-700 bg-slate-900/80 px-6 py-4">
        <h1 className="text-xl font-bold text-cyan-400">
          Post-Quantum Secure Update Protocol
        </h1>
        <p className="text-sm text-slate-400 mt-1">
          IoT Device Management Dashboard — CRYSTALS-Kyber & Dilithium
        </p>
      </header>

      <main className="grid grid-cols-1 lg:grid-cols-2 gap-6 p-6 max-w-7xl mx-auto">
        <CommandCenter
          onDeploy={() => runFlow('deploy')}
          onRollbackAttack={() => runFlow('rollback-attack')}
          onMitMAttack={() => runFlow('mitm-attack')}
          onReplayAttack={() => runFlow('replay-attack')}
          loading={loading}
        />
        <TargetDevice
          key={resetKey}
          updateResult={updateResult}
          stepStatuses={stepStatuses}
          loading={loading}
        />
      </main>
    </div>
  );
}

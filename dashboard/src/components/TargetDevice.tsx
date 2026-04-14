'use client';

import { UpdateResult, StepStatus } from '@/types';
import { LiveConsole } from '@/components/LiveConsole';

interface TargetDeviceProps {
  updateResult: UpdateResult | null;
  stepStatuses: StepStatus[];
  loading: boolean;
}

const STEPS = [
  'Kyber Key Decapsulation',
  'AES-256 Payload Decryption',
  'Dilithium Signature Verification',
  'SHA-3 Hash Chain Validation (Rollback Check)',
];

function StepIcon({
  status,
  index,
  isLastFailed,
}: {
  status: StepStatus;
  index: number;
  isLastFailed?: boolean;
}) {
  if (status === 'loading') {
    return (
      <div className="flex-shrink-0 w-8 h-8 rounded-full bg-cyan-500/20 flex items-center justify-center border border-cyan-500/50">
        <svg
          className="animate-spin w-5 h-5 text-cyan-400"
          xmlns="http://www.w3.org/2000/svg"
          fill="none"
          viewBox="0 0 24 24"
        >
          <circle
            className="opacity-25"
            cx="12"
            cy="12"
            r="10"
            stroke="currentColor"
            strokeWidth="4"
          />
          <path
            className="opacity-75"
            fill="currentColor"
            d="M4 12a8 8 0 018-8V0C5.373 0 0 5.373 0 12h4z"
          />
        </svg>
      </div>
    );
  }
  if (status === 'success') {
    return (
      <div className="flex-shrink-0 w-8 h-8 rounded-full bg-emerald-500/20 flex items-center justify-center border border-emerald-500/50">
        <svg
          className="w-5 h-5 text-emerald-400"
          fill="none"
          stroke="currentColor"
          viewBox="0 0 24 24"
        >
          <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M5 13l4 4L19 7" />
        </svg>
      </div>
    );
  }
  if (status === 'error') {
    return (
      <div
        className={`flex-shrink-0 w-8 h-8 rounded-full flex items-center justify-center border ${
          isLastFailed ? 'bg-red-500/30 border-red-500 animate-pulse' : 'bg-red-500/20 border-red-500/50'
        }`}
      >
        <svg
          className="w-5 h-5 text-red-400"
          fill="none"
          stroke="currentColor"
          viewBox="0 0 24 24"
        >
          <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M6 18L18 6M6 6l12 12" />
        </svg>
      </div>
    );
  }
  return (
    <div className="flex-shrink-0 w-8 h-8 rounded-full border border-slate-600 bg-slate-800 flex items-center justify-center">
      <span className="text-slate-500 text-sm">{index + 1}</span>
    </div>
  );
}

export function TargetDevice({
  updateResult,
  stepStatuses,
  loading,
}: TargetDeviceProps) {
  const failedStepIndex =
    stepStatuses?.findIndex((s) => s === 'error') ?? -1;

  return (
    <section className="rounded-lg border border-slate-700 bg-slate-900/50 p-6">
      <h2 className="text-lg font-semibold text-slate-200 mb-1 flex items-center gap-2">
        <span className="w-2 h-2 rounded-full bg-cyan-500" />
        Target Device (Client)
      </h2>
      <p className="text-sm text-slate-400 mb-6">
        Verification steps for received updates
      </p>

      <div className="space-y-4">
        {STEPS.map((name, i) => {
          const status = stepStatuses?.[i] ?? 'idle';
          const isLastFailed = status === 'error' && i === failedStepIndex;

          return (
            <div
              key={name}
              className={`flex items-start gap-4 p-3 rounded-lg border transition-colors duration-300 ${
                isLastFailed
                  ? 'border-red-500 bg-red-500/10 animate-pulse'
                  : status === 'success'
                    ? 'border-emerald-500/30 bg-emerald-500/5'
                    : status === 'loading'
                      ? 'border-cyan-500/30 bg-cyan-500/5'
                      : 'border-slate-700 bg-slate-800/50'
              }`}
            >
              <StepIcon status={status} index={i} isLastFailed={isLastFailed} />
              <div className="flex-1 min-w-0">
                <p
                  className={`font-medium ${
                    status === 'success'
                      ? 'text-emerald-400'
                      : status === 'error'
                        ? 'text-red-400'
                        : status === 'loading'
                          ? 'text-cyan-400'
                          : 'text-slate-300'
                  }`}
                >
                  {name}
                </p>
                {updateResult?.steps?.[i]?.message && status === 'error' && (
                  <p className="text-sm text-red-400 mt-1">
                    {updateResult.steps[i].message}
                  </p>
                )}
              </div>
            </div>
          );
        })}
      </div>

      {updateResult && !loading && (
        <div
          className={`mt-6 p-4 rounded-lg border ${
            updateResult.success
              ? 'border-emerald-500/50 bg-emerald-500/10'
              : 'border-red-500 bg-red-500/10'
          }`}
        >
          {updateResult.success ? (
            <p className="text-emerald-400 font-semibold">
              Update installed successfully. Version: {updateResult.version}
            </p>
          ) : (
            <p className="text-red-400 font-bold text-lg">
              {updateResult.errorMessage ?? 'SECURITY ALERT: Update rejected.'}
            </p>
          )}
        </div>
      )}

      {updateResult && !loading && (
        <div className="mt-6">
          <LiveConsole
            consoleLogs={updateResult.consoleLogs}
            disabled={loading}
          />
        </div>
      )}

      {loading && (
        <p className="mt-6 text-cyan-400 text-sm flex items-center gap-2">
          <svg
            className="animate-spin h-4 w-4"
            xmlns="http://www.w3.org/2000/svg"
            fill="none"
            viewBox="0 0 24 24"
          >
            <circle
              className="opacity-25"
              cx="12"
              cy="12"
              r="10"
              stroke="currentColor"
              strokeWidth="4"
            />
            <path
              className="opacity-75"
              fill="currentColor"
              d="M4 12a8 8 0 018-8V0C5.373 0 0 5.373 0 12h4z"
            />
          </svg>
          Processing update...
        </p>
      )}

      {!updateResult && !loading && (
        <p className="mt-6 text-slate-500 text-sm">
          No update received. Use the Command Center to deploy an update.
        </p>
      )}
    </section>
  );
}

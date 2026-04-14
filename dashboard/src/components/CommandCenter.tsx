'use client';

const Spinner = () => (
  <svg
    className="animate-spin h-5 w-5"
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
);

interface CommandCenterProps {
  onDeploy: () => void;
  onRollbackAttack: () => void;
  onMitMAttack: () => void;
  onReplayAttack: () => void;
  loading: boolean;
}

export function CommandCenter({
  onDeploy,
  onRollbackAttack,
  onMitMAttack,
  onReplayAttack,
  loading,
}: CommandCenterProps) {
  return (
    <section className="rounded-lg border border-slate-700 bg-slate-900/50 p-6">
      <h2 className="text-lg font-semibold text-slate-200 mb-1 flex items-center gap-2">
        <span className="w-2 h-2 rounded-full bg-emerald-500 animate-pulse" />
        Command Center (Server)
      </h2>
      <p className="text-sm text-slate-400 mb-6">
        Deploy secure updates or simulate attack vectors
      </p>

      <div className="space-y-4">
        <button
          onClick={() => onDeploy()}
          disabled={loading}
          className="w-full px-4 py-3 rounded-lg bg-emerald-600 hover:bg-emerald-500 disabled:opacity-50 disabled:cursor-not-allowed text-white font-medium transition-colors border border-emerald-500/30"
        >
          {loading ? (
            <span className="flex items-center justify-center gap-2">
              <Spinner />
              Processing...
            </span>
          ) : (
            'Deploy Secure Update (v2.0)'
          )}
        </button>

        <button
          onClick={() => onRollbackAttack()}
          disabled={loading}
          className="w-full px-4 py-3 rounded-lg bg-red-600/80 hover:bg-red-500/80 disabled:opacity-50 disabled:cursor-not-allowed text-white font-medium transition-colors border border-red-500/30"
        >
          {loading ? (
            <span className="flex items-center justify-center gap-2">
              <Spinner />
              Simulating...
            </span>
          ) : (
            'Simulate Rollback Attack (v1.0)'
          )}
        </button>

        <button
          onClick={() => onMitMAttack()}
          disabled={loading}
          className="w-full px-4 py-3 rounded-lg bg-amber-600/90 hover:bg-amber-500/90 disabled:opacity-50 disabled:cursor-not-allowed text-white font-medium transition-colors border border-amber-500/40"
        >
          {loading ? (
            <span className="flex items-center justify-center gap-2">
              <Spinner />
              Simulating...
            </span>
          ) : (
            'Simulate MITM Attack'
          )}
        </button>

        <button
          onClick={() => onReplayAttack()}
          disabled={loading}
          className="w-full px-4 py-3 rounded-lg bg-violet-600/90 hover:bg-violet-500/90 disabled:opacity-50 disabled:cursor-not-allowed text-white font-medium transition-colors border border-violet-500/40"
        >
          {loading ? (
            <span className="flex items-center justify-center gap-2">
              <Spinner />
              Simulating...
            </span>
          ) : (
            'Simulate Replay Attack'
          )}
        </button>
      </div>

      <p className="text-xs text-slate-500 mt-4">
        Tip: Deploy v2.0 first, then try rollback or replay. MITM tampers with ciphertext (fails at decrypt/signature).
      </p>
    </section>
  );
}

export interface StepResult {
  name: string;
  status: 'pending' | 'success' | 'failed';
  message?: string;
}

export type StepStatus = 'idle' | 'loading' | 'success' | 'error';

export interface UpdateResult {
  success: boolean;
  version?: string;
  errorMessage?: string;
  steps: StepResult[];
  consoleLogs?: string[];
}

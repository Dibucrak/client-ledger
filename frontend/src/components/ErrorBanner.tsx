import { AlertCircle, X } from 'lucide-react';

export function ErrorBanner({
  message,
  fieldErrors,
  onDismiss,
}: {
  message: string | null;
  fieldErrors?: Record<string, string>;
  onDismiss?: () => void;
}) {
  if (!message) return null;
  return (
    <div className="mb-4 flex items-start justify-between gap-3 rounded-lg border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-800">
      <div className="flex items-start gap-2.5">
        <AlertCircle className="mt-0.5 h-4 w-4 shrink-0 text-rose-600" />
        <div>
          <p className="font-medium">{message}</p>
          {fieldErrors && Object.keys(fieldErrors).length > 0 && (
            <ul className="mt-1 list-disc pl-5 text-xs text-rose-700">
              {Object.entries(fieldErrors).map(([field, err]) => (
                <li key={field}>
                  <span className="font-semibold">{field}:</span> {err}
                </li>
              ))}
            </ul>
          )}
        </div>
      </div>
      {onDismiss && (
        <button onClick={onDismiss} className="text-rose-500 hover:text-rose-700" aria-label="Dismiss error">
          <X className="h-4 w-4" />
        </button>
      )}
    </div>
  );
}

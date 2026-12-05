import {useMutation, useQuery, useQueryClient, type UseMutationResult, type UseQueryResult} from '@tanstack/react-query';
import {ApiError, http} from '../../shared/api/http';

export interface EvidenceDto {
  id: number;
  stepId: number;
  fileName: string;
  contentType: string;
  sizeBytes: number;
  sha256: string;
  uploadedBy: string;
  uploadedAt: string;
}

/** Largest file the backend accepts. */
export const MAX_FILE_BYTES = 20 * 1024 * 1024;
export const ACCEPTED = '.png,.jpg,.jpeg,.gif,.pdf,.txt,.log,.csv,.json,.xlsx,.docx';

const key = (stepId: number) => ['evidence', stepId] as const;

export function useEvidence(stepId: number): UseQueryResult<EvidenceDto[]> {
  return useQuery({queryKey: key(stepId), queryFn: () => http<EvidenceDto[]>(`/v1/steps/${stepId}/evidence`)});
}

export function useUploadEvidence(stepId: number): UseMutationResult<EvidenceDto[], ApiError, File[]> {
  const client = useQueryClient();
  return useMutation<EvidenceDto[], ApiError, File[]>({
    mutationFn: (files) => {
      const body = new FormData();
      files.forEach((f) => body.append('files', f));
      return http<EvidenceDto[]>(`/v1/steps/${stepId}/evidence`, {method: 'POST', body});
    },
    onSuccess: () => void client.invalidateQueries({queryKey: key(stepId)}),
  });
}

/** Files that are too large, so the user hears about them before uploading. */
export function oversized(files: File[]): File[] {
  return files.filter((f) => f.size > MAX_FILE_BYTES);
}

/** `1.2 MB`, `340 KB`, `12 B`. */
export function formatSize(bytes: number): string {
  if (bytes >= 1024 * 1024) {
    return `${(bytes / 1024 / 1024).toFixed(1)} MB`;
  }
  return bytes >= 1024 ? `${Math.round(bytes / 1024)} KB` : `${bytes} B`;
}

import {useMutation, useQuery, useQueryClient, type UseMutationResult, type UseQueryResult} from '@tanstack/react-query';
import {ApiError, http} from '../../shared/api/http';
import type {TeamDto} from '../../shared/api/types';
import type {Skin, StatusStyles, StyledStatus} from '../../shared/theme/theme';
import type {ZoneKey} from '../../shared/time/zones';
import {queryKeys} from '../steps';

export interface StatusStyleDto {
  status: StyledStatus;
  fill: string;
  text: string;
}

export interface PreferencesDto {
  timezone: ZoneKey;
  windowHours: number;
  gridMinutes: 15 | 30 | 60;
  skin: 'LIGHT' | 'DARK';
}

const stylesKey = (skin: Skin) => ['status-styles', skin] as const;
const prefsKey = ['preferences', 'me'] as const;
const apiSkin = (skin: Skin): string => skin.toUpperCase();

/** Converts the API's list into the theme's map. */
export function toStatusStyles(list: StatusStyleDto[]): Partial<StatusStyles> {
  return Object.fromEntries(list.map((s) => [s.status, {fill: s.fill, text: s.text}]));
}

export function useStatusStyles(skin: Skin): UseQueryResult<StatusStyleDto[]> {
  return useQuery({queryKey: stylesKey(skin), queryFn: () => http<StatusStyleDto[]>(`/v1/status-styles/${apiSkin(skin)}`)});
}

export function useSaveStatusStyle(skin: Skin): UseMutationResult<StatusStyleDto[], ApiError, StatusStyleDto> {
  const client = useQueryClient();
  return useMutation<StatusStyleDto[], ApiError, StatusStyleDto>({
    mutationFn: (style) =>
      http(`/v1/status-styles/${apiSkin(skin)}`, {method: 'PUT', body: JSON.stringify({styles: [style]})}),
    onSuccess: (data) => client.setQueryData(stylesKey(skin), data),
  });
}

export function useResetStatusStyles(skin: Skin): UseMutationResult<StatusStyleDto[], ApiError, undefined> {
  const client = useQueryClient();
  return useMutation<StatusStyleDto[], ApiError, undefined>({
    mutationFn: () => http(`/v1/status-styles/${apiSkin(skin)}/reset`, {method: 'POST'}),
    onSuccess: (data) => client.setQueryData(stylesKey(skin), data),
  });
}

export function useSaveTeamColour(): UseMutationResult<TeamDto, ApiError, {teamId: number; colour: string}> {
  const client = useQueryClient();
  return useMutation<TeamDto, ApiError, {teamId: number; colour: string}>({
    mutationFn: ({teamId, colour}) =>
      http(`/v1/teams/${teamId}/colour`, {method: 'PUT', body: JSON.stringify({colour})}),
    onSuccess: () => void client.invalidateQueries({queryKey: queryKeys.teams}),
  });
}

export function useResetTeamColours(): UseMutationResult<TeamDto[], ApiError, undefined> {
  const client = useQueryClient();
  return useMutation<TeamDto[], ApiError, undefined>({
    mutationFn: () => http('/v1/teams/colours/reset', {method: 'POST'}),
    onSuccess: () => void client.invalidateQueries({queryKey: queryKeys.teams}),
  });
}

export function usePreferences(): UseQueryResult<PreferencesDto> {
  return useQuery({queryKey: prefsKey, queryFn: () => http<PreferencesDto>('/v1/preferences/me')});
}

export function useSavePreferences(): UseMutationResult<PreferencesDto, ApiError, PreferencesDto> {
  const client = useQueryClient();
  return useMutation<PreferencesDto, ApiError, PreferencesDto>({
    mutationFn: (prefs) => http('/v1/preferences/me', {method: 'PUT', body: JSON.stringify(prefs)}),
    onSuccess: (data) => client.setQueryData(prefsKey, data),
  });
}

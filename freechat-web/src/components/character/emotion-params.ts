export type EmotionParamsConfig = {
  baseUrl?: string;
  roleProfileId?: string;
  protocol?: string;
};

export const DEFAULT_EMOTION_ROLE_PROFILE_ID = 'calm_restrained';

export function normalizeEmotionRoleProfileId(raw?: string): string {
  switch (raw?.trim().toLowerCase()) {
    case 'upbeat_extrovert':
    case 'warm':
      return 'upbeat_extrovert';
    case 'slow_burn':
      return 'slow_burn';
    case 'calm_restrained':
    case 'direct':
    case 'balanced':
      return 'calm_restrained';
    case 'sensitive_guarded':
    case 'direct_sensitive':
    case 'sensitive':
      return 'sensitive_guarded';
    default:
      return DEFAULT_EMOTION_ROLE_PROFILE_ID;
  }
}

export function parseEmotionParams(raw?: string): EmotionParamsConfig {
  if (!raw) {
    return {};
  }
  try {
    const parsed = JSON.parse(raw);
    return parsed && typeof parsed === 'object'
      ? (parsed as EmotionParamsConfig)
      : {};
  } catch {
    return {};
  }
}

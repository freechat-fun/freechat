export type EmotionParamsConfig = {
  baseUrl?: string;
  roleProfileId?: string;
  protocol?: string;
  timeoutMs?: number;
};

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

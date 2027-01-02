import { useEffect, useState } from 'react';
import { useTranslation } from 'react-i18next';
import {
  FormControl,
  FormHelperText,
  InputLabel,
  MenuItem,
  Select,
  Stack,
  TextField,
} from '@mui/material';
import { CheckRounded } from '@mui/icons-material';
import { ConfirmModal } from '..';
import { defaultEmotionBaseURLs } from '../../configs/model-providers-config';
import {
  extractModelName,
  extractModelProvider,
  toModelInfo,
} from '../../libs/template_utils';
import type { EmotionParamsConfig } from './emotion-params';

type EmotionModelSettingsProps = {
  open: boolean;
  modelId: string;
  defaultParams: EmotionParamsConfig;
  onClose: () => void;
  onConfirm: (nextModelId: string, params: EmotionParamsConfig) => void;
};

export default function EmotionModelSettings({
  open,
  modelId,
  defaultParams,
  onClose,
  onConfirm,
}: EmotionModelSettingsProps) {
  const { t } = useTranslation(['character', 'button']);
  const provider = extractModelProvider(modelId) ?? 'dash_scope';

  const [modelName, setModelName] = useState(extractModelName(modelId) ?? '');
  const [baseUrl, setBaseUrl] = useState(defaultParams.baseUrl ?? '');
  const [roleProfileId, setRoleProfileId] = useState(
    defaultParams.roleProfileId ?? 'direct_sensitive'
  );
  const [protocol, setProtocol] = useState(defaultParams.protocol ?? 'auto');
  const [timeoutMs, setTimeoutMs] = useState<string>(
    defaultParams.timeoutMs !== undefined ? String(defaultParams.timeoutMs) : ''
  );

  useEffect(() => {
    if (open) {
      setModelName(extractModelName(modelId) ?? '');
      setBaseUrl(defaultParams.baseUrl ?? '');
      setRoleProfileId(defaultParams.roleProfileId ?? 'direct_sensitive');
      setProtocol(defaultParams.protocol ?? 'auto');
      setTimeoutMs(
        defaultParams.timeoutMs !== undefined
          ? String(defaultParams.timeoutMs)
          : ''
      );
    }
  }, [open, modelId, defaultParams]);

  const baseUrlPlaceholder =
    provider === 'open_ai'
      ? defaultEmotionBaseURLs.open_ai
      : provider === 'google_ai'
        ? defaultEmotionBaseURLs.google_ai
        : 'https://<workspace>.<region>.maas.aliyuncs.com/compatible-mode/v1';

  function handleConfirm(): void {
    const trimmedModel = modelName.trim();
    const nextModelId = trimmedModel
      ? toModelInfo(provider, trimmedModel, 'decision')
      : modelId;

    const params: EmotionParamsConfig = {
      roleProfileId: roleProfileId || 'direct_sensitive',
      protocol: protocol || 'auto',
    };
    if (baseUrl.trim()) {
      params.baseUrl = baseUrl.trim();
    }
    if (timeoutMs.trim() !== '' && !Number.isNaN(Number(timeoutMs))) {
      const clamped = Math.max(
        1000,
        Math.min(15000, Math.round(Number(timeoutMs)))
      );
      params.timeoutMs = clamped;
    }

    onConfirm(nextModelId, params);
  }

  return (
    <ConfirmModal
      open={open}
      onClose={(_event, reason) => reason !== 'backdropClick' && onClose()}
      dialog={{
        title: t('Emotion Model Settings'),
      }}
      button={{
        text: t('button:Confirm'),
        startIcon: <CheckRounded />,
      }}
      onConfirm={handleConfirm}
    >
      <Stack spacing={2} sx={{ minWidth: { xs: '100%', sm: '26rem' }, mt: 1 }}>
        <TextField
          size="small"
          label={t('Model Name')}
          value={modelName}
          onChange={(event) => setModelName(event.target.value)}
          fullWidth
        />

        <TextField
          size="small"
          label={t('Endpoint URL (optional)')}
          placeholder={baseUrlPlaceholder}
          value={baseUrl}
          onChange={(event) => setBaseUrl(event.target.value)}
          helperText={t(
            'HTTPS endpoint only. Custom endpoints require a dedicated Emotion API Key.'
          )}
          fullWidth
        />

        <FormControl size="small" fullWidth>
          <InputLabel id="emotion-role-profile-label">
            {t('Personality Preset')}
          </InputLabel>
          <Select
            labelId="emotion-role-profile-label"
            label={t('Personality Preset')}
            value={roleProfileId}
            onChange={(event) => setRoleProfileId(event.target.value)}
          >
            <MenuItem value="direct_sensitive">
              {t('Direct & Sensitive')}
            </MenuItem>
            <MenuItem value="upbeat_extrovert">
              {t('Upbeat & Spontaneous')}
            </MenuItem>
          </Select>
          <FormHelperText>
            {t(
              'Controls baseline hormone levels, sensitivity, and decay pace.'
            )}
          </FormHelperText>
        </FormControl>

        <FormControl size="small" fullWidth>
          <InputLabel id="emotion-protocol-label">
            {t('Encoder Protocol')}
          </InputLabel>
          <Select
            labelId="emotion-protocol-label"
            label={t('Encoder Protocol')}
            value={protocol}
            onChange={(event) => setProtocol(event.target.value)}
          >
            <MenuItem value="auto">{t('Auto (Recommended)')}</MenuItem>
            <MenuItem value="native_decision">
              {t('Native Decision Model')}
            </MenuItem>
            <MenuItem value="openai_chat_json">
              {t('OpenAI-Compatible Chat JSON')}
            </MenuItem>
          </Select>
        </FormControl>

        <TextField
          size="small"
          type="number"
          label={t('Timeout ms (optional)')}
          placeholder="8000"
          value={timeoutMs}
          onChange={(event) => setTimeoutMs(event.target.value)}
          slotProps={{
            htmlInput: {
              min: 1000,
              max: 15000,
              step: 500,
            },
          }}
          fullWidth
        />
      </Stack>
    </ConfirmModal>
  );
}

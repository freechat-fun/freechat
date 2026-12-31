import { useEffect, useState } from 'react';
import { useTranslation } from 'react-i18next';
import {
  FormControl,
  FormHelperText,
  InputLabel,
  MenuItem,
  Select,
  Stack,
  Switch,
  TextField,
  Typography,
} from '@mui/material';
import { CheckRounded } from '@mui/icons-material';
import { ConfirmModal, DynamicFlexBox, OptionTooltip } from '..';
import { HelpIcon } from '../icon';
import { LiveModelCapability, LiveParamsConfig } from '../../libs/live_chat';

type LiveModelSettingsProps = {
  open: boolean;
  capability?: LiveModelCapability;
  defaultParams: LiveParamsConfig;
  onClose: () => void;
  onConfirm: (params: LiveParamsConfig) => void;
};

export default function LiveModelSettings({
  open,
  capability,
  defaultParams,
  onClose,
  onConfirm,
}: LiveModelSettingsProps) {
  const { t } = useTranslation(['character', 'button']);

  const [voice, setVoice] = useState(
    defaultParams.voice ?? capability?.defaultVoice ?? 'coral'
  );
  const [speechEagerness, setSpeechEagerness] = useState<
    'low' | 'medium' | 'high'
  >(defaultParams.speechEagerness ?? 'medium');
  const [enableVideoInput, setEnableVideoInput] = useState(
    Boolean(defaultParams.enableVideoInput)
  );
  const [enableScreenShare, setEnableScreenShare] = useState(
    Boolean(defaultParams.enableScreenShare)
  );
  const [videoRequiresByok, setVideoRequiresByok] = useState(
    defaultParams.videoRequiresByok ?? true
  );
  const [baseUrl, setBaseUrl] = useState(defaultParams.baseUrl ?? '');

  useEffect(() => {
    if (open) {
      const capVoices = capability?.voices ?? [];
      const fallbackVoice =
        capability?.defaultVoice ?? capVoices[0]?.id ?? 'coral';
      const initialVoice = defaultParams.voice ?? fallbackVoice;
      const validVoice =
        capVoices.length > 0 && !capVoices.some((v) => v.id === initialVoice)
          ? fallbackVoice
          : initialVoice;
      setVoice(validVoice);
      setSpeechEagerness(defaultParams.speechEagerness ?? 'medium');
      setEnableVideoInput(Boolean(defaultParams.enableVideoInput));
      setEnableScreenShare(Boolean(defaultParams.enableScreenShare));
      setVideoRequiresByok(defaultParams.videoRequiresByok ?? true);
      setBaseUrl(defaultParams.baseUrl ?? '');
    }
  }, [open, defaultParams, capability]);

  const voices = capability?.voices ?? [];
  const eagernessOptions = capability?.speechEagernessOptions ?? [
    'low',
    'medium',
    'high',
  ];
  const isQwenAudioLive =
    capability?.provider === 'dash_scope' &&
    Boolean(capability?.name?.toLowerCase().startsWith('qwen-audio-')) &&
    Boolean(capability?.name?.toLowerCase().endsWith('-live'));
  const isAudioOnlyCapability =
    Boolean(capability) &&
    !capability?.supportsVideoInput &&
    !capability?.supportsScreenShare;

  return (
    <ConfirmModal
      open={open}
      onClose={(_event, reason) => reason !== 'backdropClick' && onClose()}
      dialog={{
        title: t('Realtime Voice & Video Settings'),
      }}
      button={{
        text: t('button:Confirm'),
        startIcon: <CheckRounded />,
      }}
      onConfirm={() => {
        onConfirm({
          baseUrl: baseUrl.trim() || undefined,
          voice: voice || undefined,
          speechEagerness,
          enableVideoInput:
            Boolean(capability?.supportsVideoInput) && enableVideoInput,
          enableScreenShare:
            Boolean(capability?.supportsScreenShare) && enableScreenShare,
          videoRequiresByok,
          idleTimeoutSeconds: defaultParams.idleTimeoutSeconds ?? 120,
        });
      }}
    >
      <Stack spacing={2} sx={{ minWidth: '22rem', mt: 1 }}>
        <FormControl size="small" fullWidth>
          <InputLabel id="live-voice-select-label">{t('Voice')}</InputLabel>
          <Select
            labelId="live-voice-select-label"
            label={t('Voice')}
            value={voice}
            onChange={(event) => setVoice(event.target.value)}
          >
            {voices.map((v) => {
              const localizedName = t(`liveVoice_${v.id}_name`, {
                defaultValue: v.name,
              });
              const localizedDesc = v.description
                ? t(`liveVoice_${v.id}_desc`, {
                    defaultValue: v.description,
                  })
                : '';
              return (
                <MenuItem key={v.id} value={v.id}>
                  {localizedDesc
                    ? `${localizedName} — ${localizedDesc}`
                    : localizedName}
                </MenuItem>
              );
            })}
            {voices.length === 0 && <MenuItem value={voice}>{voice}</MenuItem>}
          </Select>
        </FormControl>

        <FormControl size="small" fullWidth disabled={isQwenAudioLive}>
          <InputLabel id="live-eagerness-select-label">
            {t('Speech Eagerness')}
          </InputLabel>
          <Select
            labelId="live-eagerness-select-label"
            label={t('Speech Eagerness')}
            value={speechEagerness}
            onChange={(event) =>
              setSpeechEagerness(
                event.target.value as 'low' | 'medium' | 'high'
              )
            }
          >
            {eagernessOptions.map((opt) => (
              <MenuItem key={opt} value={opt}>
                {t(`liveSpeechEagerness_${opt}`, { defaultValue: opt })}
              </MenuItem>
            ))}
          </Select>
          <FormHelperText>
            {isQwenAudioLive
              ? t(
                  'This model uses native full-duplex semantic turn detection automatically.'
                )
              : t('Takes effect when starting a new Live call.')}
          </FormHelperText>
        </FormControl>

        <DynamicFlexBox>
          <Typography variant="body2">{t('Enable Video Input')}</Typography>
          <Switch
            disabled={!capability?.supportsVideoInput}
            checked={
              Boolean(capability?.supportsVideoInput) && enableVideoInput
            }
            sx={{ ml: 'auto' }}
            onChange={() => setEnableVideoInput(!enableVideoInput)}
          />
        </DynamicFlexBox>

        <DynamicFlexBox>
          <Typography variant="body2">{t('Enable Screen Share')}</Typography>
          <Switch
            disabled={!capability?.supportsScreenShare}
            checked={
              Boolean(capability?.supportsScreenShare) && enableScreenShare
            }
            sx={{ ml: 'auto' }}
            onChange={() => setEnableScreenShare(!enableScreenShare)}
          />
        </DynamicFlexBox>

        {isAudioOnlyCapability && (
          <FormHelperText sx={{ mt: -1 }}>
            {t(
              'This model supports realtime audio only; video input and screen sharing are unavailable.'
            )}
          </FormHelperText>
        )}

        <DynamicFlexBox>
          <Typography variant="body2">
            {t('Free trial audio-only (video requires BYOK)')}
          </Typography>
          <OptionTooltip
            title={t(
              'When enabled, users on creator trial quota can only use audio; video and screen sharing require their own Live API Key.'
            )}
          >
            <HelpIcon />
          </OptionTooltip>
          <Switch
            checked={videoRequiresByok}
            sx={{ ml: 'auto' }}
            onChange={() => setVideoRequiresByok(!videoRequiresByok)}
          />
        </DynamicFlexBox>

        <TextField
          size="small"
          label={t('Custom Base URL (HTTPS)')}
          placeholder={
            capability?.provider === 'dash_scope'
              ? 'https://<WorkspaceId>.cn-beijing.maas.aliyuncs.com'
              : (capability?.defaultBaseUrl ?? 'https://api.openai.com/v1')
          }
          value={baseUrl}
          onChange={(event) => setBaseUrl(event.target.value)}
          helperText={
            isQwenAudioLive
              ? t(
                  'Required for Qwen-Audio-4-Live. Enter your regional Bailian workspace endpoint (e.g. https://<WorkspaceId>.cn-beijing.maas.aliyuncs.com or ap-southeast-1).'
                )
              : capability?.provider === 'dash_scope'
                ? t(
                    'Enter your regional Bailian workspace endpoint (e.g. https://<WorkspaceId>.cn-beijing.maas.aliyuncs.com or ap-southeast-1) or full WebRTC HTTPS URL.'
                  )
                : t(
                    'Optional. Must be an HTTPS endpoint on the platform allowlist.'
                  )
          }
          fullWidth
        />
      </Stack>
    </ConfirmModal>
  );
}

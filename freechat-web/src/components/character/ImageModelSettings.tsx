import { useEffect, useState } from 'react';
import { useTranslation } from 'react-i18next';
import {
  FormControl,
  InputLabel,
  MenuItem,
  Select,
  Stack,
  Switch,
  TextField,
  Typography,
} from '@mui/material';
import { CheckRounded } from '@mui/icons-material';
import { ConfirmModal, DynamicFlexBox } from '..';
import { defaultBaseURLs } from '../../configs/model-providers-config';
import {
  extractModelName,
  extractModelProvider,
  toModelInfo,
} from '../../libs/template_utils';

export type ImageParamsConfig = {
  baseUrl?: string;
  size?: string;
  quality?: string;
  outputFormat?: string;
  moderation?: string;
  aspectRatio?: string;
  imageSize?: string;
  promptExtend?: boolean;
  seed?: number;
  negativePrompt?: string;
};

export function parseImageParams(raw?: string): ImageParamsConfig {
  if (!raw) {
    return {};
  }
  try {
    const parsed = JSON.parse(raw);
    return parsed && typeof parsed === 'object'
      ? (parsed as ImageParamsConfig)
      : {};
  } catch {
    return {};
  }
}

type ImageModelSettingsProps = {
  open: boolean;
  modelId: string;
  defaultParams: ImageParamsConfig;
  onClose: () => void;
  onConfirm: (nextModelId: string, params: ImageParamsConfig) => void;
};

export default function ImageModelSettings({
  open,
  modelId,
  defaultParams,
  onClose,
  onConfirm,
}: ImageModelSettingsProps) {
  const { t } = useTranslation(['character', 'button']);
  const provider = extractModelProvider(modelId) ?? 'dash_scope';
  const modelType = provider === 'dash_scope' ? 'multimodal' : 'text2image';

  const [modelName, setModelName] = useState(extractModelName(modelId) ?? '');
  const [baseUrl, setBaseUrl] = useState(defaultParams.baseUrl ?? '');
  const [size, setSize] = useState(defaultParams.size ?? 'auto');
  const [quality, setQuality] = useState(defaultParams.quality ?? 'auto');
  const [outputFormat, setOutputFormat] = useState(
    defaultParams.outputFormat ?? 'png'
  );
  const [moderation, setModeration] = useState(
    defaultParams.moderation ?? 'auto'
  );
  const [aspectRatio, setAspectRatio] = useState(
    defaultParams.aspectRatio ?? '3:4'
  );
  const [imageSize, setImageSize] = useState(defaultParams.imageSize ?? '1K');
  const [promptExtend, setPromptExtend] = useState(
    defaultParams.promptExtend ?? true
  );
  const [seed, setSeed] = useState<string>(
    defaultParams.seed !== undefined ? String(defaultParams.seed) : ''
  );
  const [negativePrompt, setNegativePrompt] = useState(
    defaultParams.negativePrompt ?? ''
  );

  useEffect(() => {
    if (open) {
      setModelName(extractModelName(modelId) ?? '');
      setBaseUrl(defaultParams.baseUrl ?? '');
      setSize(defaultParams.size ?? 'auto');
      setQuality(defaultParams.quality ?? 'auto');
      setOutputFormat(defaultParams.outputFormat ?? 'png');
      setModeration(defaultParams.moderation ?? 'auto');
      setAspectRatio(defaultParams.aspectRatio ?? '3:4');
      setImageSize(defaultParams.imageSize ?? '1K');
      setPromptExtend(defaultParams.promptExtend ?? true);
      setSeed(
        defaultParams.seed !== undefined ? String(defaultParams.seed) : ''
      );
      setNegativePrompt(defaultParams.negativePrompt ?? '');
    }
  }, [open, modelId, defaultParams]);

  const baseUrlPlaceholder =
    provider === 'open_ai'
      ? defaultBaseURLs.open_ai
      : provider === 'google_ai'
        ? defaultBaseURLs.google_ai
        : defaultBaseURLs.dash_scope;

  function handleConfirm(): void {
    const trimmedModel = modelName.trim();
    const nextModelId = trimmedModel
      ? toModelInfo(provider, trimmedModel, modelType)
      : modelId;

    const params: ImageParamsConfig = {};
    if (baseUrl.trim()) {
      params.baseUrl = baseUrl.trim();
    }

    if (provider === 'dash_scope') {
      if (size) params.size = size;
      params.promptExtend = promptExtend;
      if (seed.trim() !== '' && !Number.isNaN(Number(seed))) {
        params.seed = Number(seed);
      }
      if (negativePrompt.trim()) {
        params.negativePrompt = negativePrompt.trim();
      }
    } else if (provider === 'open_ai') {
      if (size) params.size = size;
      if (quality) params.quality = quality;
      if (outputFormat) params.outputFormat = outputFormat;
      if (moderation) params.moderation = moderation;
    } else if (provider === 'google_ai') {
      if (aspectRatio) params.aspectRatio = aspectRatio;
      if (imageSize) params.imageSize = imageSize;
    }

    onConfirm(nextModelId, params);
  }

  return (
    <ConfirmModal
      open={open}
      onClose={(_event, reason) => reason !== 'backdropClick' && onClose()}
      dialog={{
        title: t('Image Model Settings'),
      }}
      button={{
        text: t('button:Confirm'),
        startIcon: <CheckRounded />,
      }}
      onConfirm={handleConfirm}
    >
      <Stack spacing={2} sx={{ minWidth: { xs: '100%', sm: '24rem' }, mt: 1 }}>
        <TextField
          size="small"
          label={t('Model Name')}
          value={modelName}
          onChange={(event) => setModelName(event.target.value)}
          fullWidth
        />

        {provider === 'dash_scope' && (
          <>
            <FormControl size="small" fullWidth>
              <InputLabel id="dashscope-image-size-label">
                {t('Size')}
              </InputLabel>
              <Select
                labelId="dashscope-image-size-label"
                label={t('Size')}
                value={size}
                onChange={(event) => setSize(event.target.value)}
              >
                <MenuItem value="auto">auto</MenuItem>
                <MenuItem value="1K">1K</MenuItem>
                <MenuItem value="2K">2K</MenuItem>
                <MenuItem value="720*1280">720*1280 (9:16)</MenuItem>
                <MenuItem value="1024*1024">1024*1024 (1:1)</MenuItem>
                <MenuItem value="1280*720">1280*720 (16:9)</MenuItem>
                <MenuItem value="768*1024">768*1024 (3:4)</MenuItem>
                <MenuItem value="1024*768">1024*768 (4:3)</MenuItem>
                <MenuItem value="1328*1328">1328*1328 (1:1 HD)</MenuItem>
                <MenuItem value="1104*1472">1104*1472 (3:4 HD)</MenuItem>
                <MenuItem value="1472*1104">1472*1104 (4:3 HD)</MenuItem>
              </Select>
            </FormControl>

            <DynamicFlexBox>
              <Typography variant="body2">{t('Prompt Extend')}</Typography>
              <Switch
                checked={promptExtend}
                sx={{ ml: 'auto' }}
                onChange={() => setPromptExtend(!promptExtend)}
              />
            </DynamicFlexBox>

            <TextField
              size="small"
              type="number"
              label={t('Seed (optional)')}
              value={seed}
              onChange={(event) => setSeed(event.target.value)}
              fullWidth
            />

            <TextField
              size="small"
              label={t('Negative Prompt (optional)')}
              value={negativePrompt}
              onChange={(event) => setNegativePrompt(event.target.value)}
              fullWidth
            />
          </>
        )}

        {provider === 'open_ai' && (
          <>
            <FormControl size="small" fullWidth>
              <InputLabel id="openai-image-size-label">{t('Size')}</InputLabel>
              <Select
                labelId="openai-image-size-label"
                label={t('Size')}
                value={size}
                onChange={(event) => setSize(event.target.value)}
              >
                <MenuItem value="auto">auto</MenuItem>
                <MenuItem value="1024x1536">1024x1536 (Portrait)</MenuItem>
                <MenuItem value="1024x1024">1024x1024 (Square)</MenuItem>
                <MenuItem value="1536x1024">1536x1024 (Landscape)</MenuItem>
              </Select>
            </FormControl>

            <FormControl size="small" fullWidth>
              <InputLabel id="openai-image-quality-label">
                {t('Quality')}
              </InputLabel>
              <Select
                labelId="openai-image-quality-label"
                label={t('Quality')}
                value={quality}
                onChange={(event) => setQuality(event.target.value)}
              >
                <MenuItem value="auto">auto</MenuItem>
                <MenuItem value="low">low</MenuItem>
                <MenuItem value="medium">medium</MenuItem>
                <MenuItem value="high">high</MenuItem>
              </Select>
            </FormControl>

            <FormControl size="small" fullWidth>
              <InputLabel id="openai-image-format-label">
                {t('Output Format')}
              </InputLabel>
              <Select
                labelId="openai-image-format-label"
                label={t('Output Format')}
                value={outputFormat}
                onChange={(event) => setOutputFormat(event.target.value)}
              >
                <MenuItem value="png">png</MenuItem>
                <MenuItem value="jpeg">jpeg</MenuItem>
                <MenuItem value="webp">webp</MenuItem>
              </Select>
            </FormControl>

            <FormControl size="small" fullWidth>
              <InputLabel id="openai-image-moderation-label">
                {t('Moderation')}
              </InputLabel>
              <Select
                labelId="openai-image-moderation-label"
                label={t('Moderation')}
                value={moderation}
                onChange={(event) => setModeration(event.target.value)}
              >
                <MenuItem value="auto">auto</MenuItem>
                <MenuItem value="low">low</MenuItem>
              </Select>
            </FormControl>
          </>
        )}

        {provider === 'google_ai' && (
          <>
            <FormControl size="small" fullWidth>
              <InputLabel id="google-image-aspect-label">
                {t('Aspect Ratio')}
              </InputLabel>
              <Select
                labelId="google-image-aspect-label"
                label={t('Aspect Ratio')}
                value={aspectRatio}
                onChange={(event) => setAspectRatio(event.target.value)}
              >
                <MenuItem value="3:4">3:4 (Portrait)</MenuItem>
                <MenuItem value="9:16">9:16 (Tall)</MenuItem>
                <MenuItem value="1:1">1:1 (Square)</MenuItem>
                <MenuItem value="4:3">4:3 (Landscape)</MenuItem>
                <MenuItem value="16:9">16:9 (Wide)</MenuItem>
              </Select>
            </FormControl>

            <FormControl size="small" fullWidth>
              <InputLabel id="google-image-size-label">
                {t('Resolution')}
              </InputLabel>
              <Select
                labelId="google-image-size-label"
                label={t('Resolution')}
                value={imageSize}
                onChange={(event) => setImageSize(event.target.value)}
              >
                <MenuItem value="1K">1K</MenuItem>
                <MenuItem value="2K">2K</MenuItem>
                <MenuItem value="4K">4K</MenuItem>
              </Select>
            </FormControl>
          </>
        )}

        <TextField
          size="small"
          label={t('Custom Base URL (optional)')}
          placeholder={baseUrlPlaceholder}
          value={baseUrl}
          onChange={(event) => setBaseUrl(event.target.value)}
          fullWidth
        />
      </Stack>
    </ConfirmModal>
  );
}

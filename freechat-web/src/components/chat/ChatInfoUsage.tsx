import { Fragment, useEffect, useState } from 'react';
import { useTranslation } from 'react-i18next';
import {
  IconButton,
  TextField,
  Stack,
  Typography,
  InputAdornment,
} from '@mui/material';
import { CheckRounded, KeyRounded, TuneRounded } from '@mui/icons-material';
import { ChatSessionDTO, MemoryUsageDTO } from 'freechat-sdk';
import { FlexBox, GridBox, ConfirmModal, OptionTooltip } from '..';
import { providers as modelProviders } from '../../configs/model-providers-config';
import {
  ImageChatSessionFields,
  LiveChatContextFields,
  LiveChatSessionFields,
  LiveMemoryUsageFields,
  formatLiveUsageLabel,
} from '../../libs/live_chat';

type ChatInfoUsageProps = {
  session?: ChatSessionDTO;
  memoryUsage?: MemoryUsageDTO;
  apiKeyValue?: string;
  setApiKeyValue?: (key: string) => void;
  liveApiKeyValue?: string;
  setLiveApiKeyValue?: (key: string) => void;
  imageApiKeyValue?: string;
  setImageApiKeyValue?: (key: string) => void;
};

export default function ChatInfoUsage({
  session,
  memoryUsage,
  apiKeyValue,
  setApiKeyValue,
  liveApiKeyValue,
  setLiveApiKeyValue,
  imageApiKeyValue,
  setImageApiKeyValue,
}: ChatInfoUsageProps) {
  const { t } = useTranslation('chat');

  const [editApiKey, setEditApiKey] = useState(apiKeyValue);
  const [apiKeySettingOpen, setApiKeySettingOpen] = useState(false);
  const [editLiveApiKey, setEditLiveApiKey] = useState(liveApiKeyValue);
  const [liveApiKeySettingOpen, setLiveApiKeySettingOpen] = useState(false);
  const [editImageApiKey, setEditImageApiKey] = useState(imageApiKeyValue);
  const [imageApiKeySettingOpen, setImageApiKeySettingOpen] = useState(false);

  const liveSession = session as (ChatSessionDTO & LiveChatSessionFields) | undefined;
  const imageSession = session as (ChatSessionDTO & ImageChatSessionFields) | undefined;
  const liveContext = session?.context as (ChatSessionDTO['context'] & LiveChatContextFields) | undefined;
  const liveUsage = memoryUsage as (MemoryUsageDTO & LiveMemoryUsageFields) | undefined;

  useEffect(() => {
    setEditApiKey(apiKeyValue);
  }, [apiKeyValue]);

  useEffect(() => {
    setEditLiveApiKey(liveApiKeyValue);
  }, [liveApiKeyValue]);

  useEffect(() => {
    setEditImageApiKey(imageApiKeyValue);
  }, [imageApiKeyValue]);

  function getUsageLabel(): string {
    if (
      session?.context?.apiKeyName ||
      session?.context?.apiKeyValue ||
      session?.context?.quotaType === 'none' ||
      !session?.context?.quota
    ) {
      return '-';
    }

    const usage =
      (session?.context?.quotaType == 'messages'
        ? memoryUsage?.messageUsage
        : memoryUsage?.tokenUsage) ?? 0;
    return `${usage}/${session?.context?.quota}`;
  }

  function formatProviderSuffix(providerCode?: string): string {
    if (!providerCode) {
      return '';
    }

    const matched = modelProviders
      .filter((provider) => provider.provider === providerCode)
      .map((provider) => provider.label);
    const label = matched.length > 0 ? matched.join(', ') : providerCode;

    return ` - ${label}`;
  }

  return (
    <Fragment>
      <GridBox>
        <Typography variant="subtitle1" color="text.secondary">
          {t('My API Key', { ns: 'account' })}
        </Typography>
        <FlexBox sx={{ ml: 'auto' }}>
          <OptionTooltip
            title={
              session?.isCustomizedApiKeyEnabled
                ? t('Customize API key for the chat')
                : t('The character does not support custom API key')
            }
          >
            <div>
              <IconButton
                disabled={!session?.isCustomizedApiKeyEnabled}
                onClick={() => setApiKeySettingOpen(true)}
                size="small"
              >
                <TuneRounded />
              </IconButton>
            </div>
          </OptionTooltip>
        </FlexBox>

        <Typography variant="subtitle1" color="text.secondary">
          {t('Usage')}
        </Typography>
        <Typography variant="body2" sx={{ ml: 'auto' }}>
          {getUsageLabel()}
        </Typography>

        {liveSession?.isLiveEnabled && (
          <Fragment>
            <Typography variant="subtitle1" color="text.secondary">
              {t('My Live API Key')}
            </Typography>
            <FlexBox sx={{ ml: 'auto' }}>
              <OptionTooltip
                title={
                  liveSession.isCustomizedLiveApiKeyEnabled
                    ? t('Customize Live API key for voice & video calls')
                    : t('Custom Live API key is unavailable')
                }
              >
                <div>
                  <IconButton
                    disabled={!liveSession.isCustomizedLiveApiKeyEnabled}
                    onClick={() => setLiveApiKeySettingOpen(true)}
                    size="small"
                  >
                    <TuneRounded />
                  </IconButton>
                </div>
              </OptionTooltip>
            </FlexBox>

            <Typography variant="subtitle1" color="text.secondary">
              {t('Live Usage')}
            </Typography>
            <Typography variant="body2" sx={{ ml: 'auto' }}>
              {formatLiveUsageLabel(liveContext, liveUsage, t('min'))}
            </Typography>
          </Fragment>
        )}

        {imageSession?.isImageEnabled && (
          <Fragment>
            <Typography variant="subtitle1" color="text.secondary">
              {t('My Image API Key')}
            </Typography>
            <FlexBox sx={{ ml: 'auto' }}>
              <OptionTooltip
                title={
                  imageSession.isCustomizedImageApiKeyEnabled
                    ? t('Customize Image API key for image generation')
                    : t('Custom Image API key is unavailable')
                }
              >
                <div>
                  <IconButton
                    disabled={!imageSession.isCustomizedImageApiKeyEnabled}
                    onClick={() => setImageApiKeySettingOpen(true)}
                    size="small"
                  >
                    <TuneRounded />
                  </IconButton>
                </div>
              </OptionTooltip>
            </FlexBox>
          </Fragment>
        )}
      </GridBox>

      <ConfirmModal
        open={apiKeySettingOpen}
        onClose={(reason) =>
          reason !== 'backdropClick' && setApiKeySettingOpen(false)
        }
        dialog={{
          title: `${t('Set API Key', { ns: 'prompt' })}${formatProviderSuffix(session?.provider)}`,
        }}
        button={{
          text: t('button:Confirm'),
          startIcon: <CheckRounded />,
        }}
        onConfirm={() => {
          setApiKeyValue?.(editApiKey ?? '');
          setApiKeySettingOpen(false);
        }}
      >
        <Stack spacing={2} sx={{ mx: 2 }}>
          <Typography variant="body2">
            {t(
              'Your API key is only used for this chat and will not be obtained by anyone else.'
            )}
          </Typography>
          <TextField
            type="password"
            placeholder={t('Paste a key here...')}
            value={editApiKey}
            onChange={(event) => setEditApiKey(event.target.value)}
            slotProps={{
              input: {
                startAdornment: (
                  <InputAdornment position="start">
                    <KeyRounded />
                  </InputAdornment>
                ),
              },
            }}
            size="small"
            sx={{ minWidth: '20rem' }}
          />
        </Stack>
      </ConfirmModal>

      <ConfirmModal
        open={liveApiKeySettingOpen}
        onClose={(reason) =>
          reason !== 'backdropClick' && setLiveApiKeySettingOpen(false)
        }
        dialog={{
          title: `${t('Set Live API Key')}${formatProviderSuffix(liveSession?.liveProvider)}`,
        }}
        button={{
          text: t('button:Confirm'),
          startIcon: <CheckRounded />,
        }}
        onConfirm={() => {
          setLiveApiKeyValue?.(editLiveApiKey ?? '');
          setLiveApiKeySettingOpen(false);
        }}
      >
        <Stack spacing={2} sx={{ mx: 2 }}>
          <Typography variant="body2">
            {t(
              'Your Live API key is only used for realtime voice/video calls in this chat and bypasses creator trial limits.'
            )}
          </Typography>
          <TextField
            type="password"
            placeholder={t('Paste a Live API key here...')}
            value={editLiveApiKey ?? ''}
            onChange={(event) => setEditLiveApiKey(event.target.value)}
            slotProps={{
              input: {
                startAdornment: (
                  <InputAdornment position="start">
                    <KeyRounded />
                  </InputAdornment>
                ),
              },
            }}
            size="small"
            sx={{ minWidth: '20rem' }}
          />
        </Stack>
      </ConfirmModal>

      <ConfirmModal
        open={imageApiKeySettingOpen}
        onClose={(reason) =>
          reason !== 'backdropClick' && setImageApiKeySettingOpen(false)
        }
        dialog={{
          title: `${t('Set Image API Key')}${formatProviderSuffix(imageSession?.imageProvider)}`,
        }}
        button={{
          text: t('button:Confirm'),
          startIcon: <CheckRounded />,
        }}
        onConfirm={() => {
          setImageApiKeyValue?.(editImageApiKey ?? '');
          setImageApiKeySettingOpen(false);
        }}
      >
        <Stack spacing={2} sx={{ mx: 2 }}>
          <Typography variant="body2">
            {t(
              'Your Image API key is only used for image generation in this chat and will not be obtained by anyone else.'
            )}
          </Typography>
          <TextField
            type="password"
            placeholder={t('Paste an Image API key here...')}
            value={editImageApiKey ?? ''}
            onChange={(event) => setEditImageApiKey(event.target.value)}
            slotProps={{
              input: {
                startAdornment: (
                  <InputAdornment position="start">
                    <KeyRounded />
                  </InputAdornment>
                ),
              },
            }}
            size="small"
            sx={{ minWidth: '20rem' }}
          />
        </Stack>
      </ConfirmModal>
    </Fragment>
  );
}

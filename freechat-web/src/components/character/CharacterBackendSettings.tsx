/* eslint-disable prettier/prettier */
import {
  Fragment,
  forwardRef,
  useEffect,
  useState,
} from 'react';
import { useTranslation } from 'react-i18next';
import {
  Button,
  ButtonGroup,
  FormControl,
  FormHelperText,
  IconButton,
  MenuItem,
  Select,
  SelectChangeEvent,
  Slider,
  StackProps,
  Switch,
  Typography,
} from '@mui/material';
import {
  ArrowOutwardRounded,
  DoneRounded,
  KeyRounded,
  TuneRounded,
  UndoRounded,
} from '@mui/icons-material';
import {
  CharacterBackendDetailsDTO,
  PromptTaskDTO,
  PromptTaskDetailsDTO,
} from 'freechat-sdk';
import {
  useErrorMessageBusContext,
  useFreeChatApiContext,
} from '../../contexts';
import {
  FlexBox,
  DynamicFlexBox,
  GridBox,
  LinePlaceholder,
  OptionCard,
  OptionTooltip,
  StyledStack,
  TinyInput,
} from '..';
import { HelpIcon } from '../icon';
import {
  enabledApiKey,
  extractModelName,
  extractModelProvider,
} from '../../libs/template_utils';
import {
  defaultEmotionModels,
  defaultImageModels,
  emotionModelPresets,
  imageModelPresets,
  providers as modelProviders,
} from '../../configs/model-providers-config';
import {
  AiApiKeySettings,
  DashScopeSettings,
  GoogleAiSettings,
  OllamaSettings,
  OpenAiSettings,
} from '../prompt';
import ImageModelSettings, {
  ImageParamsConfig,
  parseImageParams,
} from './ImageModelSettings';
import EmotionModelSettings from './EmotionModelSettings';
import {
  EmotionParamsConfig,
  parseEmotionParams,
} from './emotion-params';
import LiveModelSettings from './LiveModelSettings';
import {
  LiveBackendFields,
  LiveModelCapability,
  LiveParamsConfig,
  fetchLiveCapabilities,
  parseLiveParams,
} from '../../libs/live_chat';

type EmotionBackendFields = {
  enableEmotion?: boolean;
  emotionPublic?: boolean;
  emotionModelId?: string;
  emotionApiKeyName?: string;
  emotionApiKeyValue?: string;
  emotionParams?: string;
};

type CharacterBackendSettingsProps = StackProps & {
  backend?: CharacterBackendDetailsDTO;
  onSave?: (
    backend: CharacterBackendDetailsDTO,
    promptTask?: PromptTaskDTO,
    redirectToChatPrompt?: boolean,
    redirectHash?: string
  ) => void;
  onCancel?: () => void;
};

const CharacterBackendSettings = forwardRef<
  HTMLDivElement,
  CharacterBackendSettingsProps
>((props, ref) => {
  const { t } = useTranslation('character');
  const {
    aiServiceApi,
    promptTaskApi,
    serverUrl,
  } = useFreeChatApiContext();
  const { handleError } = useErrorMessageBusContext();

  const { backend, onSave, onCancel, sx, ...others } = props;

  const [messageWindowSize, setMessageWindowSize] = useState(
    backend?.messageWindowSize ?? 50
  );
  const [longTermMemoryWindowSize, setLongTermMemoryWindowSize] = useState(
    backend?.longTermMemoryWindowSize ?? 5
  );
  const [proactiveChatWaitingTime, setProactiveChatWaitingTime] = useState(
    backend?.proactiveChatWaitingTime ?? 2
  );
  const [initQuota, setInitQuota] = useState(backend?.initQuota ?? 0);
  const [quotaType, setQuotaType] = useState(
    backend?.quotaType === 'tokens' ? backend?.quotaType : 'messages'
  );
  const [enableQuota, setEnableQuota] = useState(
    backend?.quotaType === 'messages' || backend?.quotaType === 'tokens'
  );
  const [tgBotToken, setTgBotToken] = useState(backend?.tgBotToken ?? '');
  const [enableTelegramBot, setEnableTelegramBot] = useState(
    !!backend?.tgBotToken
  );

  const [promptTask, setPromptTask] = useState<PromptTaskDetailsDTO>();
  const [provider, setProvider] = useState('open_ai');
  const [apiKeyName, setApiKeyName] = useState('');
  const [apiKeyValue, setApiKeyValue] = useState('');
  const [apiKeyNames, setApiKeyNames] = useState<string[]>([]);
  // eslint-disable-next-line @typescript-eslint/no-explicit-any
  const [parameters, setParameters] = useState<{ [key: string]: any }>({});

  const [enableImageGen, setEnableImageGen] = useState(
    Boolean(backend?.imageModelId)
  );
  const [imageModelId, setImageModelId] = useState(
    backend?.imageModelId ?? imageModelPresets[0].modelId
  );
  const [imageApiKeyName, setImageApiKeyName] = useState(
    backend?.imageApiKeyName ?? ''
  );
  const [imageApiKeyValue, setImageApiKeyValue] = useState(
    backend?.imageApiKeyValue ?? ''
  );
  const [imageApiKeyNames, setImageApiKeyNames] = useState<string[]>([]);
  const [imageParams, setImageParams] = useState<ImageParamsConfig>(() =>
    parseImageParams(backend?.imageParams)
  );
  const [openImageApiKeySetting, setOpenImageApiKeySetting] = useState(false);
  const [openImageModelSetting, setOpenImageModelSetting] = useState(false);

  const imageProvider = extractModelProvider(imageModelId) ?? 'dash_scope';

  const emotionBackend = backend as
    | (CharacterBackendDetailsDTO & EmotionBackendFields)
    | undefined;
  const [enableEmotion, setEnableEmotion] = useState(
    Boolean(emotionBackend?.enableEmotion)
  );
  const [emotionPublic, setEmotionPublic] = useState(
    Boolean(emotionBackend?.emotionPublic)
  );
  const [emotionModelId, setEmotionModelId] = useState(
    emotionBackend?.emotionModelId ?? emotionModelPresets[0].modelId
  );
  const [emotionApiKeyName, setEmotionApiKeyName] = useState(
    emotionBackend?.emotionApiKeyName ?? ''
  );
  const [emotionApiKeyValue, setEmotionApiKeyValue] = useState(
    emotionBackend?.emotionApiKeyValue ?? ''
  );
  const [emotionApiKeyNames, setEmotionApiKeyNames] = useState<string[]>([]);
  const [emotionParams, setEmotionParams] = useState<EmotionParamsConfig>(() =>
    parseEmotionParams(emotionBackend?.emotionParams)
  );
  const [openEmotionApiKeySetting, setOpenEmotionApiKeySetting] =
    useState(false);
  const [openEmotionModelSetting, setOpenEmotionModelSetting] = useState(false);

  const emotionProvider = extractModelProvider(emotionModelId) ?? 'dash_scope';
  const hasCustomEmotionBaseUrl = Boolean(emotionParams.baseUrl?.trim());

  const [modelSetting, setModelSetting] = useState(false);
  const [openApiKeySetting, setOpenApiKeySetting] = useState(false);

  const liveBackend = backend as (CharacterBackendDetailsDTO & LiveBackendFields) | undefined;
  const [enableLive, setEnableLive] = useState(Boolean(liveBackend?.enableLive));
  const [liveCapabilities, setLiveCapabilities] = useState<LiveModelCapability[]>([]);
  const [liveModelId, setLiveModelId] = useState(liveBackend?.liveModelId ?? '');
  const [liveApiKeyName, setLiveApiKeyName] = useState(liveBackend?.liveApiKeyName ?? '');
  const [liveApiKeyValue, setLiveApiKeyValue] = useState(liveBackend?.liveApiKeyValue ?? '');
  const [liveApiKeyNames, setLiveApiKeyNames] = useState<string[]>([]);
  const [liveParams, setLiveParams] = useState<LiveParamsConfig>(() =>
    parseLiveParams(liveBackend?.liveParams)
  );
  const [enableLiveQuota, setEnableLiveQuota] = useState(
    liveBackend?.liveQuotaType !== 'none'
  );
  const [liveInitQuotaMinutes, setLiveInitQuotaMinutes] = useState(
    Math.round((liveBackend?.liveInitQuota ?? 300) / 60)
  );
  const [openLiveApiKeySetting, setOpenLiveApiKeySetting] = useState(false);
  const [openLiveModelSetting, setOpenLiveModelSetting] = useState(false);

  const selectedLiveCapability = liveCapabilities.find(
    (cap) => cap.modelId === liveModelId
  );
  const liveProvider =
    selectedLiveCapability?.provider ?? extractModelProvider(liveModelId) ?? 'open_ai';

  const QUOTA_TYPES = [
    {
      label: 'Messages',
      value: 'messages',
    },
    {
      label: 'Tokens',
      value: 'tokens',
    },
  ];

  useEffect(() => {
    fetchLiveCapabilities(serverUrl ?? '')
      .then((caps) => {
        setLiveCapabilities(caps);
        if (!liveModelId && caps.length > 0) {
          setLiveModelId(caps[0].modelId);
        }
      })
      .catch(() => setLiveCapabilities([]));
  }, [serverUrl]);

  useEffect(() => {
    if (!emotionProvider) {
      return;
    }
    aiServiceApi
      ?.listAiApiKeys(emotionProvider)
      .then((resp) =>
        setEmotionApiKeyNames(
          resp
            .filter((key) => !!key.name && key.enabled)
            .map((key) => key.name as string)
        )
      )
      .catch(handleError);
  }, [aiServiceApi, handleError, emotionProvider]);

  useEffect(() => {
    if (!liveProvider) {
      return;
    }
    aiServiceApi
      ?.listAiApiKeys(liveProvider)
      .then((resp) =>
        setLiveApiKeyNames(
          resp
            .filter((key) => !!key.name && key.enabled)
            .map((key) => key.name as string)
        )
      )
      .catch(() => setLiveApiKeyNames([]));
  }, [aiServiceApi, liveProvider]);

  useEffect(() => {
    if (!imageProvider) {
      return;
    }
    aiServiceApi
      ?.listAiApiKeys(imageProvider)
      .then((resp) =>
        setImageApiKeyNames(
          resp
            .filter((key) => !!key.name && key.enabled)
            .map((key) => key.name as string)
        )
      )
      .catch(() => setImageApiKeyNames([]));
  }, [aiServiceApi, imageProvider]);

  useEffect(() => {
    setInitQuota(backend?.initQuota ?? 0);
    setQuotaType(
      backend?.quotaType === 'tokens' ? backend?.quotaType : 'messages'
    );
    setEnableQuota(
      backend?.quotaType === 'messages' || backend?.quotaType === 'tokens'
    );
    setTgBotToken(backend?.tgBotToken ?? '');
    setEnableTelegramBot(!!backend?.tgBotToken);
    setEnableImageGen(Boolean(backend?.imageModelId));
    setImageModelId(backend?.imageModelId || imageModelPresets[0].modelId);
    setImageApiKeyName(backend?.imageApiKeyName ?? '');
    setImageApiKeyValue(backend?.imageApiKeyValue ?? '');
    setImageParams(parseImageParams(backend?.imageParams));
    const emotionFields = backend as
      | (CharacterBackendDetailsDTO & EmotionBackendFields)
      | undefined;
    setEnableEmotion(Boolean(emotionFields?.enableEmotion));
    setEmotionPublic(Boolean(emotionFields?.emotionPublic));
    setEmotionModelId(
      emotionFields?.emotionModelId || emotionModelPresets[0].modelId
    );
    setEmotionApiKeyName(emotionFields?.emotionApiKeyName ?? '');
    setEmotionApiKeyValue(emotionFields?.emotionApiKeyValue ?? '');
    setEmotionParams(parseEmotionParams(emotionFields?.emotionParams));
    const liveFields = backend as (CharacterBackendDetailsDTO & LiveBackendFields) | undefined;
    const isLiveEnabled = Boolean(liveFields?.enableLive);
    setEnableLive(isLiveEnabled);
    setLiveModelId(liveFields?.liveModelId ?? '');
    setLiveApiKeyName(liveFields?.liveApiKeyName ?? '');
    setLiveApiKeyValue(liveFields?.liveApiKeyValue ?? '');
    setLiveParams(parseLiveParams(liveFields?.liveParams));
    setEnableLiveQuota(liveFields?.liveQuotaType !== 'none');
    const rawLiveQuota = liveFields?.liveInitQuota;
    const effectiveLiveQuota =
      !isLiveEnabled && (rawLiveQuota == null || rawLiveQuota === 0)
        ? 300
        : (rawLiveQuota ?? 300);
    setLiveInitQuotaMinutes(Math.round(effectiveLiveQuota / 60));
    if (backend?.chatPromptTaskId) {
      promptTaskApi
        ?.getPromptTask(backend?.chatPromptTaskId)
        .then(setPromptTask)
        .catch(handleError);
    }
  }, [backend, handleError, promptTaskApi]);

  useEffect(() => {
    aiServiceApi
      ?.listAiApiKeys(provider)
      .then((resp) =>
        setApiKeyNames(
          resp
            .filter((key) => !!key.name && key.enabled)
            .map((key) => key.name as string)
        )
      )
      .catch(handleError);
  }, [aiServiceApi, handleError, provider]);

  useEffect(() => {
    setProvider(extractModelProvider(promptTask?.modelId) ?? 'open_ai');
    setApiKeyName(promptTask?.apiKeyName ?? '');
    setApiKeyValue(promptTask?.apiKeyValue ?? '');
    setParameters({ ...promptTask?.params, modelId: promptTask?.modelId });
  }, [promptTask]);

  function handleModelProviderSelectChange(
    _event: React.SyntheticEvent | null,
    newValue: string | null
  ): void {
    if (newValue && newValue !== provider) {
      setProvider(newValue);
    }
  }

  // eslint-disable-next-line @typescript-eslint/no-explicit-any
  function handleModelSettings(parameters: { [key: string]: any }) {
    setParameters(parameters);
    setModelSetting(false);
  }

  function handleSave(
    redirectToChatPrompt: boolean = false,
    redirectHash?: string
  ) {
    const resolvedTgBotToken = enableTelegramBot ? tgBotToken.trim() : '';
    let editBackend;
    if (backend) {
      editBackend = {
        ...backend,
        messageWindowSize,
        longTermMemoryWindowSize,
        proactiveChatWaitingTime,
        enableAlbumTool: enableImageGen,
        tgBotToken: resolvedTgBotToken,
      };
    } else {
      editBackend = new CharacterBackendDetailsDTO();
      editBackend.messageWindowSize = messageWindowSize;
      editBackend.longTermMemoryWindowSize = longTermMemoryWindowSize;
      editBackend.proactiveChatWaitingTime = proactiveChatWaitingTime;
      editBackend.enableAlbumTool = enableImageGen;
      editBackend.tgBotToken = resolvedTgBotToken;
    }

    if (enableQuota) {
      editBackend.quotaType = quotaType;
      editBackend.initQuota = initQuota * (quotaType === 'tokens' ? 1000 : 1);
    }

    const editBackendWithEmotion = editBackend as CharacterBackendDetailsDTO &
      EmotionBackendFields;
    editBackendWithEmotion.enableEmotion = enableEmotion;
    editBackendWithEmotion.emotionPublic = enableEmotion ? emotionPublic : false;
    // Preserve configured model, API key, and params when toggling enableEmotion off
    // so disabling and re-enabling does not wipe creator settings.
    editBackendWithEmotion.emotionModelId = emotionModelId || '';
    editBackendWithEmotion.emotionApiKeyName = emotionApiKeyName || '';
    editBackendWithEmotion.emotionApiKeyValue = emotionApiKeyValue || '';
    editBackendWithEmotion.emotionParams =
      Object.keys(emotionParams).length > 0
        ? JSON.stringify(emotionParams)
        : '{}';

    const editBackendWithLive = editBackend as CharacterBackendDetailsDTO & LiveBackendFields;
    editBackendWithLive.enableLive = enableLive;
    editBackendWithLive.liveModelId = enableLive ? liveModelId || undefined : undefined;
    editBackendWithLive.liveApiKeyName = liveApiKeyName || undefined;
    editBackendWithLive.liveApiKeyValue = liveApiKeyValue || undefined;
    editBackendWithLive.liveParams = JSON.stringify(liveParams);
    editBackendWithLive.liveQuotaType = enableLiveQuota ? 'seconds' : 'none';
    editBackendWithLive.liveInitQuota = enableLiveQuota
      ? Math.max(0, liveInitQuotaMinutes) * 60
      : 0;

    editBackend.imageModelId = enableImageGen ? imageModelId || '' : '';
    editBackend.imageApiKeyName = enableImageGen ? imageApiKeyName || '' : '';
    editBackend.imageApiKeyValue = enableImageGen ? imageApiKeyValue || '' : '';
    editBackend.imageParams =
      enableImageGen && Object.keys(imageParams).length > 0
        ? JSON.stringify(imageParams)
        : '{}';

    const { modelId, ...modelParameters } = parameters;

    const editPromptTask = new PromptTaskDTO();
    editPromptTask.apiKeyName = apiKeyName;
    editPromptTask.apiKeyValue = apiKeyValue;
    editPromptTask.modelId = modelId;
    editPromptTask.params = modelParameters;

    onSave?.(editBackend, editPromptTask, redirectToChatPrompt, redirectHash);
  }

  return (
    <Fragment>
      <StyledStack
        ref={ref}
        sx={{
          '&:hover, &:focus-within': { transform: 'none' },
          ...sx,
        }}
        {...others}
      >
        <OptionCard>
          <DynamicFlexBox>
            <Typography variant="body2">
              {t('Message Window')}
            </Typography>
            <OptionTooltip
              title={t(
                'Set the maximum number of historical messages sent to the model.'
              )}
            >
              <HelpIcon />
            </OptionTooltip>
            <DynamicFlexBox sx={{ ml: 'auto' }}>
              <TinyInput
                type="number"
                slotProps={{
                  htmlInput: {
                    min: 10,
                    max: 500,
                    step: 10,
                  },
                }}
                value={messageWindowSize}
                onChange={(event) => setMessageWindowSize(+event.target.value)}
              />
            </DynamicFlexBox>
          </DynamicFlexBox>
          <Slider
            value={messageWindowSize}
            min={10}
            max={500}
            step={10}
            valueLabelDisplay="auto"
            onChange={(_event, newValue) =>
              setMessageWindowSize(newValue as number)
            }
          />
        </OptionCard>

        <OptionCard>
          <DynamicFlexBox>
            <Typography variant="body2">
              {t('Long Term Memory Window')}
            </Typography>
            <OptionTooltip
              title={t(
                'Set the maximum number of long term memory turns (a turn includes a user message and a character reply) sent to the model, 0 to disable. Recalled long-term memory messages will be placed at the top of the historical message window.'
              )}
            >
              <HelpIcon />
            </OptionTooltip>
            <DynamicFlexBox sx={{ ml: 'auto' }}>
              <TinyInput
                type="number"
                slotProps={{
                  htmlInput: {
                    min: 0,
                    max: 30,
                    step: 5,
                  },
                }}
                value={longTermMemoryWindowSize}
                onChange={(event) =>
                  setLongTermMemoryWindowSize(+event.target.value)
                }
              />
            </DynamicFlexBox>
          </DynamicFlexBox>
          <Slider
            value={longTermMemoryWindowSize}
            step={5}
            min={0}
            max={30}
            valueLabelDisplay="auto"
            onChange={(_event, newValue) =>
              setLongTermMemoryWindowSize(newValue as number)
            }
          />
        </OptionCard>

        <OptionCard>
          <DynamicFlexBox>
            <Typography variant="body2">
              {t('Proactive Chat Waiting Time')}
            </Typography>
            <OptionTooltip
              title={t(
                'Set the number of minutes to wait before evoking a proactive message, 0 to disable.'
              )}
            >
              <HelpIcon />
            </OptionTooltip>
            <DynamicFlexBox sx={{ ml: 'auto' }}>
              <TinyInput
                type="number"
                slotProps={{
                  htmlInput: {
                    min: 0,
                    max: 60,
                    step: 1,
                  },
                }}
                value={proactiveChatWaitingTime}
                onChange={(event) =>
                  setProactiveChatWaitingTime(+event.target.value)
                }
              />
            </DynamicFlexBox>
          </DynamicFlexBox>
          <Slider
            value={proactiveChatWaitingTime}
            step={1}
            min={0}
            max={60}
            valueLabelDisplay="auto"
            onChange={(_event, newValue) =>
              setProactiveChatWaitingTime(newValue as number)
            }
          />
        </OptionCard>

        <OptionCard>
          <DynamicFlexBox>
            <Typography variant="body2">
              {t('Quota Limit')}
            </Typography>
            <OptionTooltip
              title={t(
                'After reaching the quota limit, users need to use their own API-Key to continue chatting.'
              )}
            >
              <HelpIcon />
            </OptionTooltip>
            <Switch
              checked={enableQuota}
              sx={{ ml: 'auto' }}
              onChange={() => setEnableQuota(!enableQuota)}
            />
          </DynamicFlexBox>

          <DynamicFlexBox>
            <ButtonGroup
              disabled={!enableQuota}
              size="small"
              variant="contained"
              sx={{
                border: 0,
                boxShadow: 0,
                borderRadius: 2,
              }}
            >
              {QUOTA_TYPES.map((item) => (
                <Button
                  key={`quota-type-${item.value}`}
                  value={item.value}
                  color="info"
                  onClick={() => setQuotaType(item.value)}
                  size="small"
                  sx={{
                    fontSize: '0.6rem',
                    borderRadius: 2,
                    color:
                      quotaType === item.value ? 'text.default' : 'GrayText',
                    backgroundColor:
                    quotaType === item.value ? 'primary' : 'transparent',
                  }}
                >
                  {item.label}
                </Button>
              ))}
            </ButtonGroup>

            <DynamicFlexBox
              sx={{ ml: 'auto', justifyContent: 'space-between' }}
            >
              <TinyInput
                disabled={!enableQuota}
                type="number"
                slotProps={{
                  htmlInput: {
                    min: 0,
                    max: 10000,
                    step: 10,
                  },
                }}
                value={initQuota}
                onChange={(event) => setInitQuota(+event.target.value)}
              />
              <Typography
                sx={{
                  display: quotaType === 'tokens' ? 'block' : 'none',
                }}
              >
                K
              </Typography>
            </DynamicFlexBox>
          </DynamicFlexBox>
        </OptionCard>

        <OptionCard>
          <GridBox>
            <Typography variant="body2">
              {t('Model')}
            </Typography>
            <FormControl sx={{ flex: 1 }} size="small">
              <Select
                value={provider}
                onChange={(event: SelectChangeEvent) => 
                  handleModelProviderSelectChange(null, event.target.value)
                }
                displayEmpty
                sx={{ flex: 1 }}
              >
                {modelProviders.map((p) => (
                  <MenuItem value={p.provider} key={`options-${p.provider}`}>
                    {p.label}
                  </MenuItem>
                ))}
              </Select>
            </FormControl>

            <Typography variant="body2">
              {' '}
            </Typography>
            <DynamicFlexBox
              sx={{
                mt: 2,
                justifyContent: 'space-between',
              }}
            >
              <Button
                size="small"
                variant="outlined"
                color={apiKeyName || apiKeyValue ? 'inherit' : 'error'}
                disabled={!enabledApiKey(provider)}
                startIcon={<KeyRounded />}
                onClick={() => setOpenApiKeySetting(true)}
              >
                {t('API Key')}
              </Button>
              <Button
                size="small"
                variant="outlined"
                color={parameters?.modelId ? 'primary' : 'error'}
                disabled={!provider}
                startIcon={<TuneRounded />}
                onClick={() => setModelSetting(true)}
              >
                {t('button:Tune')}
              </Button>
            </DynamicFlexBox>
          </GridBox>
        </OptionCard>

        <OptionCard data-testid="emotion-option-card">
          <DynamicFlexBox>
            <Typography variant="body2">
              {t('Emotion')}
            </Typography>
            <OptionTooltip
              title={t(
                'Enable training-free homeostatic emotion state modeling using a decision model.'
              )}
            >
              <HelpIcon />
            </OptionTooltip>
            <Switch
              checked={enableEmotion}
              sx={{ ml: 'auto' }}
              slotProps={{ input: { 'aria-label': 'enable-emotion' } }}
              onChange={() => {
                const next = !enableEmotion;
                setEnableEmotion(next);
                if (next && !emotionModelId) {
                  const preferred =
                    defaultEmotionModels[
                      provider as keyof typeof defaultEmotionModels
                    ] ?? emotionModelPresets[0].modelId;
                  setEmotionModelId(preferred);
                }
              }}
            />
          </DynamicFlexBox>

          <DynamicFlexBox sx={{ mt: 1.5 }}>
            <Typography variant="body2" color={enableEmotion ? 'text.primary' : 'text.disabled'}>
              {t('Public Emotion State')}
            </Typography>
            <OptionTooltip
              title={t(
                'Allow chat users to view the character emotion dashboard and explanation in chat.'
              )}
            >
              <HelpIcon />
            </OptionTooltip>
            <Switch
              checked={emotionPublic}
              disabled={!enableEmotion}
              sx={{ ml: 'auto' }}
              slotProps={{ input: { 'aria-label': 'emotion-public' } }}
              onChange={() => setEmotionPublic(!emotionPublic)}
            />
          </DynamicFlexBox>

          <GridBox sx={{ mt: 2 }}>
            <Typography variant="body2">{t('Decision Model')}</Typography>
            <FormControl
              sx={{ flex: 1 }}
              size="small"
              disabled={!enableEmotion}
            >
              <Select
                value={emotionModelId}
                displayEmpty
                onChange={(event: SelectChangeEvent) => {
                  const nextModelId = event.target.value;
                  const prevProvider = extractModelProvider(emotionModelId);
                  const nextProvider = extractModelProvider(nextModelId);
                  setEmotionModelId(nextModelId);
                  if (prevProvider !== nextProvider) {
                    setEmotionApiKeyName('');
                    setEmotionApiKeyValue('');
                    setEmotionParams({});
                  }
                }}
              >
                {emotionModelPresets.map((preset) => (
                  <MenuItem key={preset.modelId} value={preset.modelId}>
                    {preset.name} ({preset.provider})
                  </MenuItem>
                ))}
                {emotionModelId &&
                  !emotionModelPresets.some(
                    (preset) => preset.modelId === emotionModelId
                  ) && (
                    <MenuItem value={emotionModelId}>
                      {extractModelName(emotionModelId)} ({emotionProvider})
                    </MenuItem>
                  )}
              </Select>
              {enableEmotion &&
                hasCustomEmotionBaseUrl &&
                !emotionApiKeyName &&
                !emotionApiKeyValue && (
                  <FormHelperText error>
                    {t(
                      'Custom endpoint requires a dedicated Emotion API Key.'
                    )}
                  </FormHelperText>
                )}
              {enableEmotion &&
                !hasCustomEmotionBaseUrl &&
                emotionProvider === provider && (
                  <FormHelperText>
                    {t(
                      'Same provider as chat model with default endpoint: leave Emotion API Key blank to inherit main key.'
                    )}
                  </FormHelperText>
                )}
            </FormControl>

            <Typography variant="body2"> </Typography>
            <DynamicFlexBox sx={{ mt: 1, justifyContent: 'space-between' }}>
              <Button
                size="small"
                variant="outlined"
                color={
                  emotionApiKeyName ||
                  emotionApiKeyValue ||
                  (!hasCustomEmotionBaseUrl && emotionProvider === provider)
                    ? 'inherit'
                    : 'error'
                }
                disabled={!enableEmotion}
                startIcon={<KeyRounded />}
                onClick={() => setOpenEmotionApiKeySetting(true)}
              >
                {t('API Key')}
              </Button>
              <Button
                size="small"
                variant="outlined"
                disabled={!enableEmotion || !emotionModelId}
                startIcon={<TuneRounded />}
                onClick={() => setOpenEmotionModelSetting(true)}
              >
                {t('button:Tune')}
              </Button>
            </DynamicFlexBox>
          </GridBox>
        </OptionCard>

        <OptionCard>
          <DynamicFlexBox>
            <Typography variant="body2">
              {t('Realtime Voice & Video (Live)')}
            </Typography>
            <OptionTooltip
              title={t(
                'Enable full-duplex realtime voice and optional video calls. Distinct from turn-based TTS.'
              )}
            >
              <HelpIcon />
            </OptionTooltip>
            <Switch
              checked={enableLive}
              sx={{ ml: 'auto' }}
              onChange={() => {
                const next = !enableLive;
                setEnableLive(next);
                if (next && enableLiveQuota && liveInitQuotaMinutes <= 0) {
                  setLiveInitQuotaMinutes(5);
                }
              }}
            />
          </DynamicFlexBox>

          <GridBox sx={{ mt: 2 }}>
            <Typography variant="body2">{t('Live Model')}</Typography>
            <FormControl sx={{ flex: 1 }} size="small" disabled={!enableLive}>
              <Select
                value={liveModelId}
                displayEmpty
                onChange={(event: SelectChangeEvent) => {
                  const nextModelId = event.target.value;
                  const prevProvider = extractModelProvider(liveModelId);
                  const nextProvider = extractModelProvider(nextModelId);
                  const nextCap = liveCapabilities.find(
                    (cap) => cap.modelId === nextModelId
                  );
                  setLiveModelId(nextModelId);
                  if (prevProvider !== nextProvider) {
                    setLiveApiKeyName('');
                    setLiveApiKeyValue('');
                    setLiveParams((prev) => ({
                      ...prev,
                      baseUrl: undefined,
                      voice: nextCap?.defaultVoice ?? undefined,
                      enableVideoInput:
                        Boolean(nextCap?.supportsVideoInput) &&
                        Boolean(prev.enableVideoInput),
                      enableScreenShare:
                        Boolean(nextCap?.supportsScreenShare) &&
                        Boolean(prev.enableScreenShare),
                    }));
                  } else if (nextCap) {
                    setLiveParams((prev) => {
                      const voiceStillValid =
                        prev.voice &&
                        nextCap.voices.some((v) => v.id === prev.voice);
                      return {
                        ...prev,
                        voice: voiceStillValid
                          ? prev.voice
                          : (nextCap.defaultVoice ?? undefined),
                        enableVideoInput:
                          Boolean(nextCap.supportsVideoInput) &&
                          Boolean(prev.enableVideoInput),
                        enableScreenShare:
                          Boolean(nextCap.supportsScreenShare) &&
                          Boolean(prev.enableScreenShare),
                      };
                    });
                  }
                }}
              >
                {liveCapabilities.map((cap) => (
                  <MenuItem key={cap.modelId} value={cap.modelId}>
                    {cap.name} ({cap.provider})
                  </MenuItem>
                ))}
                {liveCapabilities.length === 0 && (
                  <MenuItem value="[open_ai]gpt-live-1.2|live">
                    gpt-live-1.2 (open_ai)
                  </MenuItem>
                )}
                {liveCapabilities.length === 0 && (
                  <MenuItem value="[google_ai]gemini-4-live|live">
                    gemini-4-live (google_ai)
                  </MenuItem>
                )}
              </Select>
              {liveProvider === provider && (
                <FormHelperText>
                  {t(
                    'Same provider as chat model: leave Live API Key blank to inherit main key.'
                  )}
                </FormHelperText>
              )}
            </FormControl>

            <Typography variant="body2"> </Typography>
            <DynamicFlexBox sx={{ mt: 1, justifyContent: 'space-between' }}>
              <Button
                size="small"
                variant="outlined"
                color={
                  liveApiKeyName || liveApiKeyValue || liveProvider === provider
                    ? 'inherit'
                    : 'error'
                }
                disabled={!enableLive}
                startIcon={<KeyRounded />}
                onClick={() => setOpenLiveApiKeySetting(true)}
              >
                {t('API Key')}
              </Button>
              <Button
                size="small"
                variant="outlined"
                disabled={!enableLive || !liveModelId}
                startIcon={<TuneRounded />}
                onClick={() => setOpenLiveModelSetting(true)}
              >
                {t('button:Tune')}
              </Button>
            </DynamicFlexBox>
          </GridBox>

          <DynamicFlexBox sx={{ mt: 2 }}>
            <Typography variant="body2">{t('Live Trial Quota (min)')}</Typography>
            <OptionTooltip
              title={t(
                'Limit free trial Live call minutes per chat before chatters must supply their own Live API Key.'
              )}
            >
              <HelpIcon />
            </OptionTooltip>
            <Switch
              disabled={!enableLive}
              checked={enableLiveQuota}
              sx={{ ml: 'auto' }}
              onChange={() => setEnableLiveQuota(!enableLiveQuota)}
            />
          </DynamicFlexBox>
          <DynamicFlexBox sx={{ mt: 1 }}>
            <Slider
              disabled={!enableLive || !enableLiveQuota}
              value={liveInitQuotaMinutes}
              min={0}
              max={60}
              step={1}
              valueLabelDisplay="auto"
              onChange={(_event, newValue) =>
                setLiveInitQuotaMinutes(newValue as number)
              }
              sx={{ flex: 1, mr: 2 }}
            />
            <TinyInput
              disabled={!enableLive || !enableLiveQuota}
              type="number"
              slotProps={{
                htmlInput: {
                  min: 0,
                  max: 180,
                  step: 1,
                },
              }}
              value={liveInitQuotaMinutes}
              onChange={(event) =>
                setLiveInitQuotaMinutes(Math.max(0, +event.target.value))
              }
            />
          </DynamicFlexBox>
        </OptionCard>

        <OptionCard>
          <DynamicFlexBox>
            <Typography variant="body2">
              {t('Image Generation')}
            </Typography>
            <OptionTooltip
              title={t(
                'Generate or edit character photos dynamically during chat.'
              )}
            >
              <HelpIcon />
            </OptionTooltip>
            <Switch
              checked={enableImageGen}
              sx={{ ml: 'auto' }}
              onChange={() => {
                const next = !enableImageGen;
                setEnableImageGen(next);
                if (next && !imageModelId) {
                  const preferred =
                    defaultImageModels[
                      provider as keyof typeof defaultImageModels
                    ] ?? imageModelPresets[0].modelId;
                  setImageModelId(preferred);
                }
              }}
            />
          </DynamicFlexBox>

          <GridBox sx={{ mt: 2 }}>
            <Typography variant="body2">{t('Image Model')}</Typography>
            <FormControl
              sx={{ flex: 1 }}
              size="small"
              disabled={!enableImageGen}
            >
              <Select
                value={imageModelId}
                displayEmpty
                onChange={(event: SelectChangeEvent) => {
                  const nextModelId = event.target.value;
                  const prevProvider = extractModelProvider(imageModelId);
                  const nextProvider = extractModelProvider(nextModelId);
                  setImageModelId(nextModelId);
                  if (prevProvider !== nextProvider) {
                    setImageApiKeyName('');
                    setImageApiKeyValue('');
                    setImageParams({});
                  }
                }}
              >
                {imageModelPresets.map((preset) => (
                  <MenuItem key={preset.modelId} value={preset.modelId}>
                    {preset.name} ({preset.provider})
                  </MenuItem>
                ))}
                {imageModelId &&
                  !imageModelPresets.some(
                    (preset) => preset.modelId === imageModelId
                  ) && (
                    <MenuItem value={imageModelId}>
                      {extractModelName(imageModelId)} ({imageProvider})
                    </MenuItem>
                  )}
              </Select>
              {imageProvider === provider && (
                <FormHelperText>
                  {t(
                    'Same provider as chat model: leave Image API Key blank to inherit main key.'
                  )}
                </FormHelperText>
              )}
            </FormControl>

            <Typography variant="body2"> </Typography>
            <DynamicFlexBox sx={{ mt: 1, justifyContent: 'space-between' }}>
              <Button
                size="small"
                variant="outlined"
                color={
                  imageApiKeyName ||
                  imageApiKeyValue ||
                  imageProvider === provider
                    ? 'inherit'
                    : 'error'
                }
                disabled={!enableImageGen}
                startIcon={<KeyRounded />}
                onClick={() => setOpenImageApiKeySetting(true)}
              >
                {t('API Key')}
              </Button>
              <Button
                size="small"
                variant="outlined"
                disabled={!enableImageGen || !imageModelId}
                startIcon={<TuneRounded />}
                onClick={() => setOpenImageModelSetting(true)}
              >
                {t('button:Tune')}
              </Button>
            </DynamicFlexBox>
          </GridBox>
        </OptionCard>

        <OptionCard>
          <DynamicFlexBox>
            <Typography variant="body2">
              {t('Moderation Model')}
            </Typography>
            <OptionTooltip title={t('Set up the moderation model.')}>
              <IconButton disabled>
                <TuneRounded />
              </IconButton>
            </OptionTooltip>
            <Switch checked={false} disabled sx={{ ml: 'auto' }} />
          </DynamicFlexBox>
        </OptionCard>

        <OptionCard>
          <DynamicFlexBox>
            <Typography variant="body2">
              {t('Telegram Bot Token')}
            </Typography>
            <OptionTooltip
              title={t(
                'Bind a Telegram bot to this backend. Paste the bot token issued by @BotFather; the bot id is derived from the token prefix.'
              )}
            >
              <HelpIcon />
            </OptionTooltip>
            <Switch
              checked={enableTelegramBot}
              sx={{ ml: 'auto' }}
              onChange={() => setEnableTelegramBot(!enableTelegramBot)}
            />
          </DynamicFlexBox>
          <DynamicFlexBox>
            <TinyInput
              disabled={!enableTelegramBot}
              type="password"
              autoComplete="off"
              placeholder="123456789:ABCdef..."
              value={tgBotToken}
              onChange={(event) => setTgBotToken(event.target.value)}
              sx={{ maxWidth: undefined, flex: 1 }}
            />
          </DynamicFlexBox>
        </OptionCard>

        <OptionCard>
          <DynamicFlexBox>
            <Typography variant="body2">
              {t('Prompt Template')}
            </Typography>
            <OptionTooltip title={t('Adjust prompt words.')}>
              <IconButton onClick={() => handleSave(true, '#system')}>
                <ArrowOutwardRounded />
              </IconButton>
            </OptionTooltip>
          </DynamicFlexBox>
          <DynamicFlexBox>
            <Typography variant="body2">
              {t('Preset Memory')}
            </Typography>
            <OptionTooltip title={t('Adjust preset memory.')}>
              <IconButton onClick={() => handleSave(true, '#messages')}>
                <ArrowOutwardRounded />
              </IconButton>
            </OptionTooltip>
          </DynamicFlexBox>
        </OptionCard>

        <LinePlaceholder />

        <FlexBox sx={{ justifyContent: 'flex-end' }}>
          <IconButton onClick={() => onCancel?.()}>
            <UndoRounded />
          </IconButton>
          <IconButton onClick={() => handleSave(false)}>
            <DoneRounded />
          </IconButton>
        </FlexBox>
      </StyledStack>

      <AiApiKeySettings
        defaultKeyName={apiKeyName}
        defaultKeyValue={apiKeyValue}
        keyNames={apiKeyNames}
        open={openApiKeySetting}
        onClose={() => setOpenApiKeySetting(false)}
        onConfirm={(keyName, keyValue) => {
          setApiKeyName(keyName ?? '');
          setApiKeyValue(keyValue ?? '');
          setOpenApiKeySetting(false);
        }}
      />
      <OpenAiSettings
        open={modelSetting && provider === 'open_ai'}
        onClose={handleModelSettings}
        defaultParameters={parameters}
      />
      <GoogleAiSettings
        open={modelSetting && provider === 'google_ai'}
        onClose={handleModelSettings}
        defaultParameters={parameters}
      />
      <DashScopeSettings
        open={modelSetting && provider === 'dash_scope'}
        onClose={handleModelSettings}
        defaultParameters={parameters}
      />
      <OllamaSettings
        open={modelSetting && provider === 'ollama'}
        onClose={handleModelSettings}
        defaultParameters={parameters}
      />
      <AiApiKeySettings
        defaultKeyName={emotionApiKeyName}
        defaultKeyValue={emotionApiKeyValue}
        keyNames={emotionApiKeyNames}
        open={openEmotionApiKeySetting}
        onClose={() => setOpenEmotionApiKeySetting(false)}
        onConfirm={(keyName, keyValue) => {
          setEmotionApiKeyName(keyName ?? '');
          setEmotionApiKeyValue(keyValue ?? '');
          setOpenEmotionApiKeySetting(false);
        }}
      />
      <EmotionModelSettings
        open={openEmotionModelSetting}
        modelId={emotionModelId}
        defaultParams={emotionParams}
        onClose={() => setOpenEmotionModelSetting(false)}
        onConfirm={(nextModelId, nextParams) => {
          setEmotionModelId(nextModelId);
          setEmotionParams(nextParams);
          setOpenEmotionModelSetting(false);
        }}
      />
      <AiApiKeySettings
        defaultKeyName={imageApiKeyName}
        defaultKeyValue={imageApiKeyValue}
        keyNames={imageApiKeyNames}
        open={openImageApiKeySetting}
        onClose={() => setOpenImageApiKeySetting(false)}
        onConfirm={(keyName, keyValue) => {
          setImageApiKeyName(keyName ?? '');
          setImageApiKeyValue(keyValue ?? '');
          setOpenImageApiKeySetting(false);
        }}
      />
      <ImageModelSettings
        open={openImageModelSetting}
        modelId={imageModelId}
        defaultParams={imageParams}
        onClose={() => setOpenImageModelSetting(false)}
        onConfirm={(nextModelId, nextParams) => {
          setImageModelId(nextModelId);
          setImageParams(nextParams);
          setOpenImageModelSetting(false);
        }}
      />
      <AiApiKeySettings
        defaultKeyName={liveApiKeyName}
        defaultKeyValue={liveApiKeyValue}
        keyNames={liveApiKeyNames}
        open={openLiveApiKeySetting}
        onClose={() => setOpenLiveApiKeySetting(false)}
        onConfirm={(keyName, keyValue) => {
          setLiveApiKeyName(keyName ?? '');
          setLiveApiKeyValue(keyValue ?? '');
          setOpenLiveApiKeySetting(false);
        }}
      />
      <LiveModelSettings
        open={openLiveModelSetting}
        capability={selectedLiveCapability}
        defaultParams={liveParams}
        onClose={() => setOpenLiveModelSetting(false)}
        onConfirm={(params) => {
          setLiveParams(params);
          setOpenLiveModelSetting(false);
        }}
      />
    </Fragment>
  );
});

CharacterBackendSettings.displayName = 'CharacterBackendSettings';

export default CharacterBackendSettings;

/* eslint-disable prettier/prettier */
import {
  Fragment,
  forwardRef,
  useEffect,
  useRef,
  useState,
} from 'react';
import { useTranslation } from 'react-i18next';
import {
  Box,
  Button,
  ButtonGroup,
  Chip,
  CircularProgress,
  FormControl,
  FormHelperText,
  FormLabel,
  IconButton,
  InputLabel,
  MenuItem,
  Radio,
  RadioGroup,
  Select,
  SelectChangeEvent,
  Slider,
  StackProps,
  Switch,
  TextField,
  Typography,
} from '@mui/material';
import {
  ArrowOutwardRounded,
  AudioFileRounded,
  DoneRounded,
  KeyRounded,
  PlayCircleFilledRounded,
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
import { enabledApiKey, extractModelProvider } from '../../libs/template_utils';
import { providers as modelProviders } from '../../configs/model-providers-config';
import {
  AiApiKeySettings,
  AzureOpenAiSettings,
  DashScopeSettings,
  OllamaSettings,
  OpenAiSettings,
} from '../prompt';
import LiveModelSettings from './LiveModelSettings';
import {
  LiveBackendFields,
  LiveModelCapability,
  LiveParamsConfig,
  fetchLiveCapabilities,
  parseLiveParams,
} from '../../libs/live_chat';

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

const MAX_FILE_SIZE = 1 * 1024 * 1024;
let idCounter = 0;

const CharacterBackendSettings = forwardRef<
  HTMLDivElement,
  CharacterBackendSettingsProps
>((props, ref) => {
  const { t } = useTranslation('character');
  const {
    aiServiceApi,
    characterApi,
    promptTaskApi,
    ttsServiceApi,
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
  const [enableAlbumTool, setEnableAlbumTool] = useState(
    backend?.enableAlbumTool ?? false
  );
  const [enableTts, setEnableTts] = useState(backend?.enableTts ?? false);
  const [ttsBuiltinSpeaders, setTtsBuiltinSpeakers] = useState<Array<string>>(
    []
  );
  const [ttsSpeakerIdx, setTtsSpeakerIdx] = useState(backend?.ttsSpeakerIdx);
  const [ttsSpeakerWav, setTtsSpeakerWav] = useState(backend?.ttsSpeakerWav);
  const [ttsSpeakerType, setTtsSpeakerType] = useState(
    backend?.ttsSpeakerType ?? 'idx'
  );
  const [tgBotToken, setTgBotToken] = useState(backend?.tgBotToken ?? '');
  const [enableTelegramBot, setEnableTelegramBot] = useState(
    !!backend?.tgBotToken
  );
  const [fileUploading, setFileUploading] = useState(false);
  const [fileInvalid, setFileInvalid] = useState(false);

  const fileInputId = useRef(`voice-file-upload-input-${idCounter}`).current;
  const fileInputRef = useRef<HTMLInputElement | null>(null);
  const [playing, setPlaying] = useState(false);
  const audioRefs = useRef(
    Array.from({ length: 2 }, () => ({
      current: null as HTMLAudioElement | null,
    }))
  );

  const [promptTask, setPromptTask] = useState<PromptTaskDetailsDTO>();
  const [provider, setProvider] = useState('open_ai');
  const [apiKeyName, setApiKeyName] = useState('');
  const [apiKeyValue, setApiKeyValue] = useState('');
  const [apiKeyNames, setApiKeyNames] = useState<string[]>([]);
  const [imageModelId, setImageModelId] = useState<string | undefined>(backend?.imageModelId ?? '');
  // eslint-disable-next-line @typescript-eslint/no-explicit-any
  const [parameters, setParameters] = useState<{ [key: string]: any }>({});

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
    idCounter++;
  }, []);

  useEffect(() => {
    ttsServiceApi
      ?.listTtsBuiltinSpeakers()
      .then((resp) => {
        setTtsBuiltinSpeakers(resp);
      })
      .catch(handleError);
  }, [ttsServiceApi, handleError]);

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
    setInitQuota(backend?.initQuota ?? 0);
    setQuotaType(
      backend?.quotaType === 'tokens' ? backend?.quotaType : 'messages'
    );
    setEnableQuota(
      backend?.quotaType === 'messages' || backend?.quotaType === 'tokens'
    );
    setEnableAlbumTool(backend?.enableAlbumTool ?? false);
    setEnableTts(backend?.enableTts ?? false);
    setTtsSpeakerIdx(backend?.ttsSpeakerIdx);
    setTtsSpeakerWav(backend?.ttsSpeakerWav);
    setTtsSpeakerType(backend?.ttsSpeakerType ?? 'idx');
    setTgBotToken(backend?.tgBotToken ?? '');
    setEnableTelegramBot(!!backend?.tgBotToken);
    setImageModelId(backend?.imageModelId ?? '');
    const liveFields = backend as (CharacterBackendDetailsDTO & LiveBackendFields) | undefined;
    setEnableLive(Boolean(liveFields?.enableLive));
    setLiveModelId(liveFields?.liveModelId ?? '');
    setLiveApiKeyName(liveFields?.liveApiKeyName ?? '');
    setLiveApiKeyValue(liveFields?.liveApiKeyValue ?? '');
    setLiveParams(parseLiveParams(liveFields?.liveParams));
    setEnableLiveQuota(liveFields?.liveQuotaType !== 'none');
    setLiveInitQuotaMinutes(
      Math.round((liveFields?.liveInitQuota ?? 300) / 60)
    );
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
    setParameters({ ...promptTask?.params, modelId: promptTask?.modelId, imageModelId: imageModelId });
  }, [promptTask, imageModelId]);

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

  function handleFileChange(event: React.ChangeEvent<HTMLInputElement>) {
    if (!backend?.backendId || !characterApi) {
      return;
    }

    const file = event.target.files && event.target.files[0];
    if (file) {
      if (file.size > MAX_FILE_SIZE) {
        setFileInvalid(true);
      } else {
        setFileInvalid(false);
        setFileUploading(true);
        characterApi
          .uploadCharacterVoice(backend?.backendId, file)
          .then(setTtsSpeakerWav)
          .catch(handleError)
          .finally(() => setFileUploading(false));
      }
    } else {
      setFileInvalid(false);
    }
  }

  function handleFileDelete() {
    setTtsSpeakerWav((exists) => {
      if (exists && backend?.backendId && characterApi) {
        setFileUploading(true);
        characterApi
          .deleteCharacterVoice(backend.backendId, exists)
          .finally(() => setFileUploading(false));
      }
      return undefined;
    });
  }

  function handleFileModify(): void {
    if (fileInputRef.current) {
      fileInputRef.current.click();
    }
  }

  function getServiceUrl(apiPath: string): string {
    return apiPath ? serverUrl + apiPath : apiPath;
  }

  function handlePlay() {
    if (enableTts) {
      const speaker = ttsSpeakerType === 'idx' ? ttsSpeakerIdx : ttsSpeakerWav;
      const player = ttsSpeakerType === 'idx' ? 0 : 1;
      const audioUrl = `/api/v2/public/tts/play/sample/${ttsSpeakerType}/${encodeURIComponent(speaker ?? '')}`;

      if (audioRefs.current[player].current) {
        setPlaying(true);
        audioRefs.current[player].current.src = getServiceUrl(audioUrl);
        audioRefs.current[player].current.onerror = () => setPlaying(false);
        audioRefs.current[player].current.onended = () => setPlaying(false);
        // eslint-disable-next-line @typescript-eslint/no-explicit-any
        audioRefs.current[player].current.play().catch((error: any) => {
          setPlaying(false);
          handleError(error);
        });
      }
    }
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
        enableAlbumTool,
        enableTts,
        ttsSpeakerIdx,
        ttsSpeakerWav,
        ttsSpeakerType,
        tgBotToken: resolvedTgBotToken,
      };
    } else {
      editBackend = new CharacterBackendDetailsDTO();
      editBackend.messageWindowSize = messageWindowSize;
      editBackend.longTermMemoryWindowSize = longTermMemoryWindowSize;
      editBackend.proactiveChatWaitingTime = proactiveChatWaitingTime;
      editBackend.enableAlbumTool = enableAlbumTool;
      editBackend.enableTts = enableTts;
      editBackend.ttsSpeakerIdx = ttsSpeakerIdx;
      editBackend.ttsSpeakerWav = ttsSpeakerWav;
      editBackend.ttsSpeakerType = ttsSpeakerType;
      editBackend.tgBotToken = resolvedTgBotToken;
    }

    if (enableQuota) {
      editBackend.quotaType = quotaType;
      editBackend.initQuota = initQuota * (quotaType === 'tokens' ? 1000 : 1);
    }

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

    const { modelId, imageModelId, ...modelParameters } = parameters;

    if (imageModelId) {
      editBackend.imageModelId = imageModelId;
    }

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
              onChange={() => setEnableLive(!enableLive)}
            />
          </DynamicFlexBox>

          <GridBox sx={{ mt: 2 }}>
            <Typography variant="body2">{t('Live Model')}</Typography>
            <FormControl sx={{ flex: 1 }} size="small" disabled={!enableLive}>
              <Select
                value={liveModelId}
                displayEmpty
                onChange={(event: SelectChangeEvent) =>
                  setLiveModelId(event.target.value)
                }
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
              {t('Enable TTS')}
            </Typography>
            <OptionTooltip title={t('Enable characters to read replies.')}>
              <HelpIcon />
            </OptionTooltip>
            <Switch
              checked={enableTts}
              sx={{ ml: 'auto' }}
              onChange={() => setEnableTts(!enableTts)}
            />
          </DynamicFlexBox>
          <RadioGroup
            name="ttsSpeakerType"
            value={ttsSpeakerType}
            onChange={(event) => setTtsSpeakerType(event.target.value)}
            sx={{ mt: 2 }}
          >
            <GridBox sx={{ gridTemplateColumns: '1fr 5fr auto' }}>
              <Radio value="idx" disabled={!enableTts} />
              <FormControl size="small">
                <InputLabel id="builtin-voice-label">
                  {t('Builtin Voice')}
                </InputLabel>
                <Select
                  label={t('Builtin Voice')}
                  value={ttsSpeakerIdx ?? ''}
                  onChange={(event) => setTtsSpeakerIdx(event.target.value)}
                  disabled={!enableTts || ttsSpeakerType !== 'idx'}
                  sx={{ flex: 1, maxWidth: '12rem' }}
                >
                  {ttsBuiltinSpeaders.map((speaker) => (
                    <MenuItem value={speaker} key={`tts-speaker-${speaker}`}>
                      <Typography variant="body2">{speaker}</Typography>
                    </MenuItem>
                  ))}
                </Select>
              </FormControl>
              {
                playing && ttsSpeakerType === 'idx' ? (
                  <FlexBox>
                    <Box sx={{ ml: 'auto' }}>
                      <CircularProgress size="small" />
                    </Box>
                  </FlexBox>
                ) : (
                  <IconButton
                    disabled={
                      fileUploading || !enableTts || ttsSpeakerType !== 'idx'
                    }
                    size="small"
                    onClick={handlePlay}
                    sx={{  ml: 'auto' }}
                  >
                    <PlayCircleFilledRounded />
                  </IconButton>
                )
              }
              <audio ref={audioRefs.current[1]} />

              <Radio value="wav" disabled={!enableTts} />
              <FlexBox>
                <FormLabel sx={{ alignSelf: 'center' }}>
                  {t('Custom Voice')}
                </FormLabel>
                <OptionTooltip
                  title={t('MP3 format, about 5 seconds, size less than 1M.')}
                >
                  <HelpIcon />
                </OptionTooltip>
              </FlexBox>
              <FlexBox>
                <TextField
                  disabled={
                    fileUploading || !enableTts || ttsSpeakerType !== 'wav'
                  }
                  type="file"
                  id={fileInputId}
                  onChange={handleFileChange}
                  sx={{ display: 'none' }}
                  slotProps={{
                    htmlInput: {
                      ref: fileInputRef,
                      accept: 'audio/mp3, .mp3',
                    },
                  }}
                />
                <label htmlFor={fileInputId}>
                  <IconButton
                    onClick={handleFileModify}
                    disabled={
                      fileUploading || !enableTts || ttsSpeakerType !== 'wav'
                    }
                  >
                    <AudioFileRounded />
                  </IconButton>
                </label>
                <FormHelperText
                  sx={{ display: fileInvalid ? 'unset' : 'none' }}
                >
                  {t('File too large!')}
                </FormHelperText>
              </FlexBox>
            </GridBox>
            <GridBox sx={{ gridTemplateColumns: '1fr 5fr auto' }}>
              <FlexBox sx={{ flex: 1, flexWrap: 'nowrap' }} />
                {ttsSpeakerWav && (
                  <Fragment>
                    <Chip
                      disabled={!enableTts || ttsSpeakerType !== 'wav'}
                      variant="outlined"
                      color="success"
                      onDelete={handleFileDelete}
                      label={
                        <Typography
                          sx={{
                            whiteSpace: 'nowrap',
                            overflow: 'hidden',
                            textOverflow: 'ellipsis',
                            maxWidth: '10rem',
                          }}
                        >
                          {ttsSpeakerWav}
                        </Typography>
                      }
                    />
                    <IconButton
                      disabled={
                        fileUploading ||
                        !enableTts ||
                        ttsSpeakerType !== 'wav'
                      }
                      size="small"
                      onClick={handlePlay}
                      sx={{
                        display:
                          playing && ttsSpeakerType === 'wav'
                            ? 'none'
                            : 'flex',
                        ml: 'auto',
                      }}
                    >
                      <PlayCircleFilledRounded />
                    </IconButton>
                    <Box
                      sx={{
                        display:
                          playing && ttsSpeakerType === 'wav'
                            ? 'flex'
                            : 'none',
                        ml: 'auto',
                      }}
                    >
                      <CircularProgress size="small" />
                    </Box>
                  </Fragment>
                )}
                <audio ref={audioRefs.current[0]} />
            </GridBox>
          </RadioGroup>
        </OptionCard>

        <OptionCard>
          <DynamicFlexBox>
            <Typography variant="body2">
              {t('Enable Album Tool')}
            </Typography>
            <OptionTooltip
              title={t(
                'If the user wants to see photos during a chat, select one from the album to display.'
              )}
            >
              <HelpIcon />
            </OptionTooltip>
            <Switch
              checked={enableAlbumTool}
              sx={{ ml: 'auto' }}
              onChange={() => setEnableAlbumTool(!enableAlbumTool)}
            />
          </DynamicFlexBox>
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
      <AzureOpenAiSettings
        open={modelSetting && provider === 'azure_open_ai'}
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

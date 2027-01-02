import { useCallback, useEffect, useRef, useState } from 'react';
import { useTranslation } from 'react-i18next';
import {
  Alert,
  Box,
  Button,
  IconButton,
  Stack,
  useTheme,
  SxProps,
  Theme,
} from '@mui/material';
import { CallRounded, VideocamRounded } from '@mui/icons-material';
import {
  AvatarWithStatus,
  ChatBubble,
  LiveCallOverlay,
  MessageInput,
  MessagesPaneHeader,
} from '.';
import {
  ChatContentDTO,
  ChatMessageDTO,
  ChatMessageRecordDTO,
  ChatSessionDTO,
  LlmResultDTO,
} from 'freechat-sdk';
import {
  useErrorMessageBusContext,
  useFreeChatApiContext,
} from '../../contexts';
import {
  PROACTIVE_CHAT_PROMPT_EN,
  PROACTIVE_CHAT_PROMPT_ZH,
  getSenderReply,
  getSenderStatus,
} from '../../libs/chat_utils';
import { processBackground } from '../../libs/ui_utils';
import { getMessageText } from '../../libs/template_utils';
import { useChatRun } from '../../libs/use_chat_run';
import { chatRunErrorKey, hasChatRunContent } from '../../libs/chat_run';
import type { ChatRunOutcome, ChatRunStatus } from '../../libs/chat_run';

const ENABLE_BACKGROUND_KEY = 'MessagesPane.enableBackground';

type MessagesPaneProps = {
  session?: ChatSessionDTO;
  defaultDebugMode?: boolean;
  initialLiveMode?: 'audio' | 'video';
  onInitialLiveModeConsumed?: () => void;
  fullscreenMode?: boolean;
  setFullscreenMode?: (fullscreenMode: boolean) => void;
  onOpen?: () => void;
  onReceivedMessage?: (result: LlmResultDTO) => void;
  onEmotionRefresh?: () => void;
  sx?: SxProps<Theme>;
};

export default function MessagesPane(props: MessagesPaneProps) {
  return (
    <MessagesPaneSession key={props.session?.context?.chatId} {...props} />
  );
}

function MessagesPaneSession(props: MessagesPaneProps) {
  const {
    session,
    defaultDebugMode = false,
    initialLiveMode,
    onInitialLiveModeConsumed,
    fullscreenMode = false,
    setFullscreenMode,
    onOpen,
    onReceivedMessage,
    onEmotionRefresh,
    sx,
  } = props;
  const { t } = useTranslation('chat');
  const theme = useTheme();
  const { chatApi, serverUrl } = useFreeChatApiContext();
  const { handleError } = useErrorMessageBusContext();

  const [chatMessages, setChatMessages] = useState<ChatMessageRecordDTO[]>([]);
  const [textAreaValue, setTextAreaValue] = useState('');
  const [messageToSend, setMessageToSend] =
    useState<ChatMessageRecordDTO | null>(null);
  const [errorMessage, setErrorMessage] = useState('');
  const [runStatus, setRunStatus] = useState<ChatRunStatus>();
  const [assistantStatus, setAssistantStatus] = useState<ChatRunStatus>();
  const [streamResult, setStreamResult] = useState<LlmResultDTO>();
  const failedMessage = useRef<ChatMessageRecordDTO | null>(null);
  const messagesRevision = useRef(0);
  const historyCallbacks = useRef({ onOpen, handleError });
  historyCallbacks.current = { onOpen, handleError };
  const [debugMode, setDebugMode] = useState(defaultDebugMode);
  const [liveCallOpen, setLiveCallOpen] = useState(false);
  const [liveCallMode, setLiveCallMode] = useState<'audio' | 'video'>('audio');
  const [background, setBackground] = useState('');

  useEffect(() => {
    if (initialLiveMode && session?.context?.chatId) {
      setLiveCallMode(initialLiveMode);
      setLiveCallOpen(true);
      onInitialLiveModeConsumed?.();
    }
  }, [initialLiveMode, session?.context?.chatId, onInitialLiveModeConsumed]);
  const [enableBackground, setEnableBackground] = useState(
    localStorage.getItem(
      ENABLE_BACKGROUND_KEY + '-' + (session?.context?.chatId ?? '')
    ) !== '0'
  );

  const proactiveChatHandler = useRef<number | null>(null);

  const sender = session?.character;
  const context = session?.context;
  const avatarWithStatus = (
    <AvatarWithStatus status={getSenderStatus(session)} src={sender?.avatar} />
  );

  const showDebug = debugMode && !!session?.isDebugEnabled;
  const visibleStream =
    !!messageToSend &&
    hasChatRunContent(streamResult?.message, showDebug, getSenderReply);

  useChatRun({
    enabled: !!messageToSend,
    url: `${serverUrl}/api/v2/chat/send/stream/${context?.chatId}`,
    body: messageToSend ? JSON.stringify(messageToSend.message) : undefined,
    sessionId: context?.chatId,
    onUpdate: (snapshot) => {
      setRunStatus(snapshot.phase);
      setStreamResult(snapshot.result);
    },
    onFinish: handleReceiveFinish,
  });

  const handleSend = useCallback(
    (
      chatId?: string,
      userNickname?: string,
      textToSend?: string,
      processingMessage?: ChatMessageRecordDTO | null
    ) => {
      if (!textToSend?.trim() || !chatId || processingMessage) {
        return;
      }

      const content = new ChatContentDTO();
      content.type = 'text';
      content.content = textToSend.trim();

      const userMessage = new ChatMessageDTO();
      userMessage.role = 'user';
      userMessage.contents = [content];
      userMessage.name = userNickname;

      const messageRecord = new ChatMessageRecordDTO();
      messageRecord.message = userMessage;
      messageRecord.gmtCreate = new Date();

      setChatMessages((prevMessages) => {
        return [...prevMessages, messageRecord];
      });

      messagesRevision.current++;
      setStreamResult(undefined);
      setRunStatus('sending');
      setAssistantStatus(undefined);
      setMessageToSend(messageRecord);
      failedMessage.current = null;
      setErrorMessage('');
    },
    []
  );

  useEffect(() => {
    if (!context?.chatId || !chatApi) return;
    let active = true;
    const revision = messagesRevision.current;
    const request = showDebug
      ? chatApi.listDebugMessages2(context.chatId)
      : chatApi.listMessages2(context.chatId);
    void request
      .then(async (resp) => {
        if (!active) return;
        if (resp && revision === messagesRevision.current)
          setChatMessages(resp);
        historyCallbacks.current.onOpen?.();
        let bg = '';
        if (sender?.picture) {
          try {
            bg = await processBackground(
              sender.picture,
              theme.palette.mode,
              0.6
            );
          } catch {
            bg = '';
          }
        }
        if (!active) return;
        setBackground(bg);
      })
      .catch((error) => {
        if (active) historyCallbacks.current.handleError(error);
      });
    return () => {
      active = false;
    };
  }, [
    chatApi,
    showDebug,
    context?.chatId,
    theme.palette.mode,
    sender?.picture,
  ]);

  useEffect(() => {
    const savedEnableBackground = localStorage.getItem(
      ENABLE_BACKGROUND_KEY + '-' + (session?.context?.chatId ?? '')
    );
    if (savedEnableBackground) {
      setEnableBackground(savedEnableBackground !== '0');
    }
  }, [session?.context?.chatId]);

  useEffect(() => {
    localStorage.setItem(
      ENABLE_BACKGROUND_KEY + '-' + (session?.context?.chatId ?? ''),
      enableBackground ? '1' : '0'
    );
  }, [enableBackground, session?.context?.chatId]);

  useEffect(() => {
    if (proactiveChatHandler.current) {
      clearTimeout(proactiveChatHandler.current);
      proactiveChatHandler.current = null;
    }

    const proactiveChatWaitingTime = session?.proactiveChatWaitingTime ?? 0;
    const proactiveChatPrompt =
      'zh' === sender?.lang
        ? PROACTIVE_CHAT_PROMPT_ZH
        : PROACTIVE_CHAT_PROMPT_EN;

    if (
      proactiveChatWaitingTime > 0 &&
      chatMessages.length > 2 &&
      !messageToSend &&
      !assistantStatus &&
      !errorMessage
    ) {
      const lastMessage = chatMessages[chatMessages.length - 1];
      const secondToLastMessage = chatMessages[chatMessages.length - 2];

      if (
        lastMessage.message?.role === 'assistant' &&
        secondToLastMessage.message?.role === 'user' &&
        getMessageText(secondToLastMessage.message) !== proactiveChatPrompt
      ) {
        proactiveChatHandler.current = setTimeout(
          () => {
            handleSend(
              context?.chatId,
              context?.userNickname,
              proactiveChatPrompt,
              messageToSend
            );
          },
          proactiveChatWaitingTime * 60 * 1000
        );
      }
    }
    return () => {
      if (proactiveChatHandler.current)
        clearTimeout(proactiveChatHandler.current);
    };
  }, [
    assistantStatus,
    errorMessage,
    chatMessages,
    context?.chatId,
    context?.userNickname,
    handleSend,
    messageToSend,
    sender?.lang,
    session?.proactiveChatWaitingTime,
  ]);

  function handleResend(): void {
    if (!context?.chatId || !failedMessage.current || messageToSend) return;
    messagesRevision.current++;
    setStreamResult(undefined);
    setRunStatus('sending');
    setAssistantStatus(undefined);
    setMessageToSend(failedMessage.current);
    setErrorMessage('');
  }

  function handleReceiveFinish(outcome: ChatRunOutcome): void {
    const { result, status } = outcome;
    messagesRevision.current++;
    failedMessage.current = status === 'completed' ? null : messageToSend;
    setMessageToSend(null);
    setStreamResult(undefined);
    setRunStatus(status === 'completed' ? undefined : status);
    setErrorMessage(
      status === 'completed'
        ? ''
        : status === 'cancelled'
          ? 'The request was cancelled.'
          : chatRunErrorKey(outcome.error)
    );

    if (hasChatRunContent(result.message, showDebug, getSenderReply)) {
      const messageRecord = new ChatMessageRecordDTO();
      messageRecord.message = result.message;
      messageRecord.gmtCreate = new Date();
      if (session?.isDebugEnabled && result.tokenUsage) {
        messageRecord.ext = JSON.stringify([
          result.tokenUsage.inputTokenCount,
          result.tokenUsage.outputTokenCount,
          result.tokenUsage.totalTokenCount,
        ]);
      }
      setChatMessages((prevMessages) => [...prevMessages, messageRecord]);
    }
    if (status === 'completed') onReceivedMessage?.(result);
  }

  function handleChatReplay(index: number): void {
    if (!context?.chatId || messageToSend || index >= chatMessages.length) {
      return;
    }

    let rollbackIndex = index;
    while (
      chatMessages[rollbackIndex].message?.role !== 'user' &&
      rollbackIndex > 0
    ) {
      rollbackIndex = rollbackIndex - 1;
    }
    const rollbackCount = chatMessages.length - rollbackIndex;

    chatApi
      ?.rollbackMessages(context?.chatId, rollbackCount)
      .then(() => {
        const newMessageToSend = chatMessages[rollbackIndex];
        const newChatMessages = chatMessages.slice(0, rollbackIndex + 1);
        messagesRevision.current++;
        setChatMessages(newChatMessages);
        setStreamResult(undefined);
        setRunStatus('sending');
        setErrorMessage('');
        setMessageToSend(newMessageToSend);
        onEmotionRefresh?.();
      })
      .catch(handleError);
  }

  function handleClearMemory(chatId: string): void {
    chatApi
      ?.clearMemory(chatId)
      .then((messages) => {
        setChatMessages(messages);
        onEmotionRefresh?.();
      })
      .catch(handleError);
  }

  function getDisplayMessages(): ChatMessageRecordDTO[] {
    const proactiveChatPrompt =
      'zh' === sender?.lang
        ? PROACTIVE_CHAT_PROMPT_ZH
        : PROACTIVE_CHAT_PROMPT_EN;
    return chatMessages.filter(
      (record) =>
        !!record.message &&
        getMessageText(record.message) !== proactiveChatPrompt &&
        (record.message.role === 'user' ||
          hasChatRunContent(record.message, showDebug, getSenderReply))
    );
  }

  return (
    <Stack
      sx={{
        height: { xs: 'var(--App-height-xs)', sm: '100dvh' },
        display: 'flex',
        flexDirection: 'column',
        backgroundColor: theme.palette.background.paper,
        position: 'relative',
        overflow: 'hidden',
        backgroundImage: `url(${enableBackground ? background : ''})`,
        backgroundSize: 'cover',
        backgroundRepeat: 'no-repeat',
        ...sx,
      }}
    >
      <MessagesPaneHeader
        session={session}
        onClearHistory={handleClearMemory}
        debugMode={showDebug}
        runStatus={
          messageToSend
            ? (runStatus ?? 'sending')
            : (assistantStatus ?? runStatus)
        }
        fullscreenMode={fullscreenMode}
        disabled={!!messageToSend}
        disableBackgroundSetting={background === ''}
        enableBackground={enableBackground && background !== ''}
        setEnableBackground={setEnableBackground}
        setDebugMode={setDebugMode}
        setFullscreenMode={setFullscreenMode}
      />
      <Box
        sx={{
          position: 'relative',
          display: 'flex',
          flex: 1,
          minHeight: 0,
          flexDirection: 'column',
        }}
      >
        {session?.isLiveEnabled && (
          <Stack
            spacing={0.5}
            sx={{
              display: 'flex',
              position: 'absolute',
              left: { xs: 8, sm: 12 },
              top: { xs: 12, sm: 16 },
              zIndex: 10,
              p: 0.5,
              borderRadius: '999px',
              backgroundColor:
                theme.palette.mode === 'dark'
                  ? 'rgba(10, 14, 22, 0.44)'
                  : 'rgba(255, 255, 255, 0.52)',
              backdropFilter: 'blur(5px)',
              WebkitBackdropFilter: 'blur(5px)',
              border: '1px solid',
              borderColor:
                theme.palette.mode === 'dark'
                  ? 'rgba(255, 255, 255, 0.16)'
                  : 'rgba(255, 255, 255, 0.45)',
              boxShadow: '0 4px 14px rgba(0, 0, 0, 0.2)',
            }}
          >
            <IconButton
              size="medium"
              disabled={!!messageToSend}
              color="primary"
              title={t('Voice call')}
              aria-label="Voice call"
              sx={{
                width: { xs: 36, sm: 38 },
                height: { xs: 36, sm: 38 },
              }}
              onClick={() => {
                setLiveCallMode('audio');
                setLiveCallOpen(true);
              }}
            >
              <CallRounded sx={{ fontSize: { xs: 22, sm: 23 } }} />
            </IconButton>
            {session?.liveVideoEnabled && (
              <IconButton
                size="medium"
                disabled={!!messageToSend}
                color="primary"
                title={t('Video call')}
                aria-label="Video call"
                sx={{
                  width: { xs: 36, sm: 38 },
                  height: { xs: 36, sm: 38 },
                }}
                onClick={() => {
                  setLiveCallMode('video');
                  setLiveCallOpen(true);
                }}
              >
                <VideocamRounded sx={{ fontSize: { xs: 22, sm: 23 } }} />
              </IconButton>
            )}
          </Stack>
        )}
        <Box
          sx={{
            display: 'flex',
            flex: 1,
            minHeight: 0,
            px: 2,
            py: 3,
            overflowY: 'scroll',
            flexDirection: 'column-reverse',
          }}
        >
        <Stack spacing={2} sx={{ justifyContent: 'flex-end' }}>
          {getDisplayMessages().map((record, index) => {
            const message = record.message as ChatMessageDTO;
            const isYou = message.role === 'user';
            return (
              <Stack
                key={`message-container-${index}`}
                direction={isYou ? 'row-reverse' : 'row'}
                spacing={2}
              >
                {!isYou && avatarWithStatus}
                <ChatBubble
                  key={`message-${index}`}
                  debugMode={showDebug}
                  session={session}
                  record={record}
                  variant={isYou ? 'sent' : 'received'}
                  pending={!!messageToSend}
                  onReplay={() =>
                    handleChatReplay(chatMessages.indexOf(record))
                  }
                />
              </Stack>
            );
          })}

          {visibleStream && (
            <Stack key="streaming-message" direction="row" spacing={2}>
              {avatarWithStatus}
              <ChatBubble
                session={session}
                record={{
                  message: streamResult?.message,
                  gmtCreate: messageToSend?.gmtCreate,
                }}
                variant="received"
                debugMode={showDebug}
                pending
              />
            </Stack>
          )}
          {errorMessage && (
            <Alert
              severity={runStatus === 'cancelled' ? 'info' : 'error'}
              action={
                <Button color="inherit" onClick={handleResend}>
                  {t('Retry the request.')}
                </Button>
              }
            >
              {t(errorMessage)}
            </Alert>
          )}
        </Stack>
        </Box>
      </Box>

      {/* input message */}
      <MessageInput
        chatId={context?.chatId}
        onRunStatus={setAssistantStatus}
        disabled={!!messageToSend}
        textAreaValue={textAreaValue}
        setTextAreaValue={setTextAreaValue}
        onSubmit={() =>
          handleSend(
            context?.chatId,
            context?.userNickname,
            textAreaValue,
            messageToSend
          )
        }
      />
      {liveCallOpen && (
        <LiveCallOverlay
          open={liveCallOpen}
          mode={liveCallMode}
          serverUrl={serverUrl ?? ''}
          session={session}
          onClose={() => setLiveCallOpen(false)}
        />
      )}
    </Stack>
  );
}

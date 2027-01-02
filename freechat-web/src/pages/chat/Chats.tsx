import { useCallback, useEffect, useRef, useState } from 'react';
import { useParams, useSearchParams } from 'react-router-dom';
import { Box, DialogContentText, Typography } from '@mui/material';
import {
  useErrorMessageBusContext,
  useFreeChatApiContext,
} from '../../contexts';
import {
  ChatSessionDTO,
  ChatUpdateDTO,
  LlmResultDTO,
  MemoryUsageDTO,
  TokenUsageDTO,
} from 'freechat-sdk';
import { ChatInfoPane, ChatsPane, MessagesPane } from '../../components/chat';
import type { ChatEmotionStateData } from '../../components/chat/ChatEmotionPane';
import { ConfirmModal } from '../../components';
import { useTranslation } from 'react-i18next';
import { DeleteForeverRounded } from '@mui/icons-material';

export default function Chats() {
  const { id, mode } = useParams();
  const [searchParams, setSearchParams] = useSearchParams();

  const defaultChatId = id;
  const defaultDebugMode = mode === 'debug';
  const liveQueryParam = searchParams.get('live');
  const initialLiveMode: 'audio' | 'video' | undefined =
    liveQueryParam === 'video'
      ? 'video'
      : liveQueryParam === 'audio'
        ? 'audio'
        : undefined;

  const handleInitialLiveModeConsumed = useCallback(() => {
    setSearchParams(
      (prev) => {
        const next = new URLSearchParams(prev);
        next.delete('live');
        return next;
      },
      { replace: true }
    );
  }, [setSearchParams]);

  const { t } = useTranslation(['chat']);
  const { chatApi, serverUrl } = useFreeChatApiContext();
  const { handleError } = useErrorMessageBusContext();
  const apiBase = serverUrl || '';

  const [sessions, setSessions] = useState<ChatSessionDTO[]>([]);
  const [selectedChatId, setSelectedChatId] = useState<string | undefined>(
    defaultChatId
  );
  const [chatIdDeleted, setChatIdDeleted] = useState<string | null>();
  const [selectedSession, setSelectedSession] = useState<ChatSessionDTO>();
  const [apiKeyValue, setApiKeyValue] = useState('');
  const [liveApiKeyValue, setLiveApiKeyValue] = useState('');
  const [imageApiKeyValue, setImageApiKeyValue] = useState('');
  const [memoryUsage, setMemoryUsage] = useState<MemoryUsageDTO>();
  const [emotionState, setEmotionState] = useState<ChatEmotionStateData | null>(
    null
  );
  const [fullscreenMode, setFullscreenMode] = useState(false);

  const openChatsPane = useRef(!id);
  const emotionRequestSeqRef = useRef(0);
  const activeChatIdRef = useRef<string | undefined>(selectedChatId);

  useEffect(() => {
    activeChatIdRef.current = selectedChatId;
    setEmotionState(null);
  }, [selectedChatId]);

  const fetchEmotionState = useCallback(
    (chatId?: string, session?: ChatSessionDTO) => {
      if (!chatId || chatId !== activeChatIdRef.current) {
        return;
      }
      const seq = ++emotionRequestSeqRef.current;
      const extSession = session as
        | (ChatSessionDTO & {
            isEmotionEnabled?: boolean;
            isEmotionPublic?: boolean;
          })
        | undefined;
      if (
        !chatApi ||
        !extSession?.isEmotionEnabled ||
        !extSession?.isEmotionPublic
      ) {
        setEmotionState(null);
        return;
      }
      chatApi
        .getChatEmotionState(chatId)
        .then((data) => {
          if (
            seq !== emotionRequestSeqRef.current ||
            chatId !== activeChatIdRef.current
          ) {
            return;
          }
          if (!data) {
            setEmotionState(null);
            return;
          }
          setEmotionState(data as unknown as ChatEmotionStateData);
        })
        .catch(() => {
          if (
            seq === emotionRequestSeqRef.current &&
            chatId === activeChatIdRef.current
          ) {
            setEmotionState(null);
          }
        });
    },
    [chatApi]
  );

  function loadSessions(): void {
    if (!chatApi) {
      return;
    }
    Promise.all([
      chatApi.listChats(),
      fetch(`${apiBase}/api/v3/chat`, { credentials: 'include' })
        .then((r) => (r.ok ? r.json() : []))
        .catch(() => []),
    ])
      .then(([sdkSessions, rawSessions]) => {
        const rawByChatId = new Map<string, Record<string, unknown>>();
        if (Array.isArray(rawSessions)) {
          for (const raw of rawSessions) {
            const cid = (raw?.context as { chatId?: string } | undefined)
              ?.chatId;
            if (cid) {
              rawByChatId.set(cid, raw as Record<string, unknown>);
            }
          }
        }
        const merged = sdkSessions.map((s) => {
          const cid = s.context?.chatId;
          const raw = cid ? rawByChatId.get(cid) : undefined;
          if (!raw) {
            return s;
          }
          const rawCtx = raw.context as
            | { imageApiKeyName?: string; imageApiKeyValue?: string }
            | undefined;
          const enriched = Object.assign(s, {
            isImageEnabled: raw.isImageEnabled as boolean | undefined,
            imageProvider: raw.imageProvider as string | undefined,
            isCustomizedImageApiKeyEnabled:
              raw.isCustomizedImageApiKeyEnabled as boolean | undefined,
            isEmotionEnabled: raw.isEmotionEnabled as boolean | undefined,
            isEmotionPublic: raw.isEmotionPublic as boolean | undefined,
          });
          if (enriched.context && rawCtx) {
            Object.assign(enriched.context, {
              imageApiKeyName: rawCtx.imageApiKeyName,
              imageApiKeyValue: rawCtx.imageApiKeyValue,
            });
          }
          return enriched;
        });
        setSessions(merged);
      })
      .catch(handleError);
  }

  useEffect(() => {
    const newSelectedSession = sessions.find(
      (session) => session.context?.chatId === selectedChatId
    );
    setApiKeyValue(newSelectedSession?.context?.apiKeyValue ?? '');
    const extCtx = newSelectedSession?.context as
      | { liveApiKeyValue?: string; imageApiKeyValue?: string }
      | undefined;
    setLiveApiKeyValue(extCtx?.liveApiKeyValue ?? '');
    setImageApiKeyValue(extCtx?.imageApiKeyValue ?? '');
    setSelectedSession(newSelectedSession);
    if (selectedChatId) {
      chatApi?.getMemoryUsage(selectedChatId).then(setMemoryUsage);
    }
    fetchEmotionState(selectedChatId, newSelectedSession);
  }, [chatApi, selectedChatId, sessions, fetchEmotionState]);

  useEffect(() => {
    loadSessions();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [chatApi, serverUrl, handleError]);

  useEffect(() => {
    if (!sessions || sessions.length === 0) {
      return;
    }

    const defaultSession = sessions.find(
      (session) => session.context?.chatId === defaultChatId
    );
    if (defaultSession) {
      setSelectedChatId(defaultChatId);
    } else {
      setSelectedChatId(sessions[0].context?.chatId);
    }
  }, [defaultChatId, sessions]);

  function handleApiKeyChanged(key: string): void {
    if (!selectedChatId) {
      return;
    }

    const request = new ChatUpdateDTO();
    request.apiKeyValue = key;

    chatApi?.updateChat(selectedChatId, request).then((resp) => {
      if (!resp || !selectedSession?.context) {
        return;
      }

      const context = { ...selectedSession.context, apiKeyValue: key };
      const newSelectedSession = { ...selectedSession, context };
      setSelectedSession(newSelectedSession);
    });
  }

  function handleLiveApiKeyChanged(key: string): void {
    if (!selectedChatId) {
      return;
    }

    const request = new ChatUpdateDTO() as ChatUpdateDTO & {
      liveApiKeyValue?: string;
    };
    request.liveApiKeyValue = key;

    chatApi?.updateChat(selectedChatId, request).then((resp) => {
      if (!resp || !selectedSession?.context) {
        return;
      }

      const context = {
        ...selectedSession.context,
        liveApiKeyValue: key,
      };
      const newSelectedSession = { ...selectedSession, context };
      setLiveApiKeyValue(key);
      setSelectedSession(newSelectedSession);
    });
  }

  function handleImageApiKeyChanged(key: string): void {
    if (!selectedChatId) {
      return;
    }

    fetch(`${apiBase}/api/v3/chat/${selectedChatId}`, {
      method: 'PUT',
      credentials: 'include',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ imageApiKeyValue: key }),
    })
      .then((r) => (r.ok ? r.json() : false))
      .then((resp) => {
        if (!resp || !selectedSession?.context) {
          return;
        }
        const context = {
          ...selectedSession.context,
          imageApiKeyValue: key,
        };
        const newSelectedSession = { ...selectedSession, context };
        setImageApiKeyValue(key);
        setSelectedSession(newSelectedSession);
      })
      .catch(handleError);
  }

  function handleChatUpdate(
    userNickname: string,
    userProfile: string,
    characterNickname: string,
    about: string,
    onSaved: () => void
  ): void {
    if (!selectedChatId) {
      return;
    }

    const request = new ChatUpdateDTO();
    request.userNickname = userNickname;
    request.userProfile = userProfile;
    request.characterNickname = characterNickname;
    request.about = about;

    chatApi?.updateChat(selectedChatId, request).then((resp) => {
      if (!resp || !selectedSession?.context) {
        return;
      }

      const context = {
        ...selectedSession.context,
        userNickname,
        userProfile,
        characterNickname,
        about,
      };
      const newSelectedSession = { ...selectedSession, context };
      setSelectedSession(newSelectedSession);
      onSaved();
    });
  }

  function handleMessagesPaneOpen(): void {
    if (!selectedChatId) {
      return;
    }

    const request = new ChatUpdateDTO();
    request.gmtRead = new Date();

    chatApi?.updateChat(selectedChatId, request).then((resp) => {
      if (!resp || !selectedSession?.context) {
        return;
      }

      selectedSession.context.gmtRead = request.gmtRead;
    });
  }

  function handleReceivedMessage(result: LlmResultDTO): void {
    const preMessages = memoryUsage?.messageUsage ?? 0;
    const preInputTokens = memoryUsage?.tokenUsage?.inputTokenCount ?? 0;
    const preOutputTokens = memoryUsage?.tokenUsage?.outputTokenCount ?? 0;
    const preTotalTokens = memoryUsage?.tokenUsage?.totalTokenCount ?? 0;

    const deltaMessage = 1;
    const deltaInputTokens = result.tokenUsage?.inputTokenCount ?? 0;
    const deltaOutputTokens = result.tokenUsage?.outputTokenCount ?? 0;
    const deltaTotalTokens =
      result.tokenUsage?.totalTokenCount ??
      deltaInputTokens + deltaOutputTokens;

    const newTokenUsage = new TokenUsageDTO();
    newTokenUsage.inputTokenCount = preInputTokens + deltaInputTokens;
    newTokenUsage.outputTokenCount = preOutputTokens + deltaOutputTokens;
    newTokenUsage.totalTokenCount = preTotalTokens + deltaTotalTokens;

    const newMemoryUsage = new MemoryUsageDTO();
    newMemoryUsage.messageUsage = preMessages + deltaMessage;
    newMemoryUsage.tokenUsage = newTokenUsage;

    setMemoryUsage(newMemoryUsage);
    fetchEmotionState(selectedChatId, selectedSession);
  }

  function handleChatDelete(chatId?: string): void {
    if (chatId) {
      chatApi
        ?.deleteChat(chatId)
        .then(() => loadSessions())
        .finally(() => setChatIdDeleted(null))
        .catch(handleError);
    }
  }

  function getCharacterNickname(chatId?: string | null): string {
    if (!chatId) {
      return '';
    }

    const session = sessions.find((s) => s.context?.chatId === chatId);

    return (
      session?.context?.characterNickname ??
      session?.character?.nickname ??
      session?.character?.name ??
      ''
    );
  }

  function getCharacterName(chatId?: string | null): string {
    if (!chatId) {
      return '';
    }

    const session = sessions.find((s) => s.context?.chatId === chatId);

    return session?.character?.name ?? '';
  }

  return (
    <Box
      sx={{
        flex: 1,
        width: '100%',
        mx: 'auto',
        display: 'grid',
        backgroundColor: 'background.default',
        gridTemplateColumns: {
          xs: '1fr',
          sm: fullscreenMode ? '1fr' : '3fr 11fr 6fr',
        },
      }}
    >
      <Box
        sx={{
          display: fullscreenMode ? 'none' : undefined,
          position: { xs: 'fixed', sm: 'sticky' },
          transform: {
            xs: 'translateX(calc(100% * (var(--ChatsPane-slideIn, 0) - 1)))',
            sm: 'none',
          },
          transition: 'transform 0.2s, width 0.2s',
          zIndex: 100,
          width: '100%',
          backgroundColor: 'background.default',
        }}
      >
        <ChatsPane
          sessions={sessions}
          selectedChatId={selectedChatId}
          open={openChatsPane.current}
          onSelectChat={(chatId) => {
            openChatsPane.current = false;
            setSelectedChatId(chatId);
          }}
          onRemoveChat={setChatIdDeleted}
        />
      </Box>

      <MessagesPane
        key={selectedSession?.context?.chatId}
        session={selectedSession}
        defaultDebugMode={defaultDebugMode}
        initialLiveMode={initialLiveMode}
        onInitialLiveModeConsumed={handleInitialLiveModeConsumed}
        fullscreenMode={fullscreenMode}
        setFullscreenMode={setFullscreenMode}
        onOpen={handleMessagesPaneOpen}
        onReceivedMessage={handleReceivedMessage}
        onEmotionRefresh={() => {
          const boundChatId = selectedSession?.context?.chatId;
          if (boundChatId && boundChatId === activeChatIdRef.current) {
            fetchEmotionState(boundChatId, selectedSession);
          }
        }}
      />

      <Box
        sx={{
          display: fullscreenMode ? 'none' : undefined,
          position: { xs: 'fixed', sm: 'sticky' },
          transform: {
            xs: 'translateX(calc(100% * (var(--ChatInfoPane-slideIn, 0) + 1)))',
            sm: 'none',
          },
          transition: 'transform 0.2s, width 0.2s',
          zIndex: 100,
          width: '100%',
          backgroundColor: 'background.default',
        }}
      >
        <ChatInfoPane
          session={selectedSession}
          memoryUsage={memoryUsage}
          emotionState={
            emotionState?.chatId === selectedChatId ? emotionState : null
          }
          apiKeyValue={apiKeyValue}
          onApiKeyChanged={handleApiKeyChanged}
          liveApiKeyValue={liveApiKeyValue}
          onLiveApiKeyChanged={handleLiveApiKeyChanged}
          imageApiKeyValue={imageApiKeyValue}
          onImageApiKeyChanged={handleImageApiKeyChanged}
          onSave={handleChatUpdate}
        />
      </Box>

      <ConfirmModal
        open={!!chatIdDeleted}
        onClose={() => setChatIdDeleted(null)}
        obj={chatIdDeleted}
        dialog={{
          color: 'error',
          title: t('Do you really want to delete this chat?'),
        }}
        button={{
          color: 'error',
          text: t('button:Delete'),
          startIcon: <DeleteForeverRounded />,
        }}
        onConfirm={handleChatDelete}
      >
        <DialogContentText sx={{ whiteSpace: 'nowrap' }}>
          {getCharacterNickname(chatIdDeleted)}
          {getCharacterNickname(chatIdDeleted) !==
            getCharacterName(chatIdDeleted) && (
            <Typography
              variant="body2"
              component="span"
            >{`@${getCharacterName(chatIdDeleted)}`}</Typography>
          )}
        </DialogContentText>
      </ConfirmModal>
    </Box>
  );
}

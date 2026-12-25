import { useEffect, useRef, useState } from 'react';
import { useTranslation } from 'react-i18next';
import {
  Alert,
  Avatar,
  Box,
  Button,
  Chip,
  CircularProgress,
  Dialog,
  DialogContent,
  IconButton,
  Paper,
  Stack,
  Tooltip,
  Typography,
} from '@mui/material';
import {
  CallEndRounded,
  CameraswitchRounded,
  MicOffRounded,
  MicRounded,
  ScreenShareRounded,
  StopCircleRounded,
  StopScreenShareRounded,
  VideocamOffRounded,
  VideocamRounded,
} from '@mui/icons-material';
import { ChatSessionDTO } from 'freechat-sdk';
import { LiveAdmissionResponse } from '../../libs/live_chat';
import {
  LiveCallError,
  LiveCallMode,
  LiveCallPhase,
  LiveCaptionItem,
  LiveMediaClient,
  supportsBrowserScreenShare,
} from '../../libs/live_media_client';
import { getSenderName } from '../../libs/chat_utils';

type LiveCallOverlayProps = {
  open: boolean;
  mode: LiveCallMode;
  serverUrl: string;
  session?: ChatSessionDTO;
  onClose: () => void;
};

function formatElapsed(seconds: number): string {
  const mins = Math.floor(seconds / 60);
  const secs = seconds % 60;
  return `${String(mins).padStart(2, '0')}:${String(secs).padStart(2, '0')}`;
}

export default function LiveCallOverlay({
  open,
  mode,
  serverUrl,
  session,
  onClose,
}: LiveCallOverlayProps) {
  const { t } = useTranslation(['chat', 'button']);
  const chatId = session?.context?.chatId;
  const sender = session?.character;
  const nickname = session?.context?.characterNickname ?? getSenderName(sender);
  const liveSession = session as
    | (ChatSessionDTO & {
        isLiveEnabled?: boolean;
        liveProvider?: string;
        liveVideoEnabled?: boolean;
        liveScreenEnabled?: boolean;
      })
    | undefined;

  const [activeMode, setActiveMode] = useState<LiveCallMode>(mode);
  const [phase, setPhase] = useState<LiveCallPhase>('idle');
  const [admission, setAdmission] = useState<LiveAdmissionResponse | null>(null);
  const [localStream, setLocalStream] = useState<MediaStream | null>(null);
  const [captions, setCaptions] = useState<LiveCaptionItem[]>([]);
  const [muted, setMuted] = useState(false);
  const [videoOn, setVideoOn] = useState(mode === 'video');
  const [screenOn, setScreenOn] = useState(false);
  const [assistantSpeaking, setAssistantSpeaking] = useState(false);
  const [quotaWarning, setQuotaWarning] = useState<number | null>(null);
  const [error, setError] = useState<LiveCallError | null>(null);
  const [elapsedSeconds, setElapsedSeconds] = useState(0);

  const clientRef = useRef<LiveMediaClient | null>(null);
  const videoPreviewRef = useRef<HTMLVideoElement | null>(null);
  const captionsEndRef = useRef<HTMLDivElement | null>(null);

  useEffect(() => {
    setActiveMode(mode);
    setVideoOn(mode === 'video');
  }, [mode, open]);

  useEffect(() => {
    if (!open || !chatId) {
      return;
    }

    setPhase('connecting');
    setAdmission(null);
    setCaptions([]);
    setMuted(false);
    setVideoOn(activeMode === 'video');
    setScreenOn(false);
    setAssistantSpeaking(false);
    setQuotaWarning(null);
    setError(null);
    setElapsedSeconds(0);

    const client = new LiveMediaClient({
      serverUrl,
      chatId,
      providerHint: liveSession?.liveProvider,
      callbacks: {
        onPhaseChange: (nextPhase) => {
          setPhase(nextPhase);
          if (nextPhase === 'connected') {
            setError(null);
          }
        },
        onAdmission: setAdmission,
        onLocalStream: setLocalStream,
        onAssistantSpeaking: setAssistantSpeaking,
        onQuotaWarning: setQuotaWarning,
        onError: setError,
        onCaption: (item) => {
          setCaptions((prev) => {
            const idx = prev.findIndex((c) => c.id === item.id);
            if (idx >= 0) {
              const next = [...prev];
              next[idx] = item;
              return next;
            }
            return [...prev.slice(-30), item];
          });
        },
      },
    });

    clientRef.current = client;
    void client.start(activeMode);

    return () => {
      clientRef.current = null;
      void client.hangup('UNMOUNTED');
    };
  }, [open, chatId, activeMode, serverUrl, liveSession?.liveProvider]);

  useEffect(() => {
    if (videoPreviewRef.current) {
      videoPreviewRef.current.srcObject = localStream;
      if (localStream) {
        void videoPreviewRef.current.play().catch(() => {});
      }
    }
  }, [localStream, videoOn, screenOn]);

  useEffect(() => {
    captionsEndRef.current?.scrollIntoView({ behavior: 'smooth' });
  }, [captions]);

  useEffect(() => {
    if (phase !== 'connected') {
      return;
    }
    const timer = window.setInterval(() => {
      setElapsedSeconds((s) => s + 1);
    }, 1000);
    return () => window.clearInterval(timer);
  }, [phase]);

  async function handleHangup(): Promise<void> {
    const client = clientRef.current;
    clientRef.current = null;
    if (client) {
      await client.hangup('USER_CLOSED');
    }
    onClose();
  }

  async function handleToggleMute(): Promise<void> {
    const next = !muted;
    setMuted(next);
    await clientRef.current?.setMuted(next);
  }

  async function handleStopPlayback(): Promise<void> {
    await clientRef.current?.stopPlayback();
  }

  async function handleToggleVideo(): Promise<void> {
    try {
      const result = await clientRef.current?.setVideoEnabled(!videoOn);
      if (typeof result === 'boolean') {
        setVideoOn(result);
        setError(null);
      }
    } catch (err) {
      const typed = err as {
        code?: string;
        message?: string;
        requiresByok?: boolean;
      };
      setError({
        code: typed?.code || 'LIVE_VIDEO_ERROR',
        message: typed?.message || 'Unable to toggle camera.',
        requiresByok: Boolean(typed?.requiresByok),
      });
    }
  }

  async function handleFlipCamera(): Promise<void> {
    try {
      await clientRef.current?.flipCamera();
    } catch (err) {
      setError({
        code: 'CAMERA_FLIP_FAILED',
        message:
          err instanceof Error ? err.message : 'Unable to switch camera.',
      });
    }
  }

  async function handleToggleScreen(): Promise<void> {
    try {
      const result = await clientRef.current?.setScreenShareEnabled(!screenOn);
      if (typeof result === 'boolean') {
        setScreenOn(result);
        setError(null);
      }
    } catch (err) {
      const typed = err as {
        code?: string;
        message?: string;
        requiresByok?: boolean;
      };
      setError({
        code: typed?.code || 'LIVE_SCREEN_ERROR',
        message: typed?.message || 'Unable to share screen.',
        requiresByok: Boolean(typed?.requiresByok),
      });
    }
  }

  const canUseVideo = Boolean(liveSession?.liveVideoEnabled);
  const canUseScreen =
    Boolean(liveSession?.liveScreenEnabled) && supportsBrowserScreenShare();
  const hasVideoTrack =
    Boolean(localStream && localStream.getVideoTracks().length > 0) &&
    (videoOn || screenOn);

  return (
    <Dialog
      open={open}
      onClose={(_event, reason) => {
        if (reason !== 'backdropClick') {
          void handleHangup();
        }
      }}
      fullWidth
      maxWidth="sm"
      sx={{
        '& .MuiDialog-container': {
          alignItems: { xs: 'flex-start', sm: 'center' },
        },
      }}
      slotProps={{
        backdrop: {
          sx: {
            backgroundColor: hasVideoTrack
              ? 'rgba(0, 0, 0, 0.22)'
              : 'rgba(0, 0, 0, 0.10)',
          },
        },
        paper: {
          sx: {
            bgcolor: hasVideoTrack
              ? 'rgba(10, 14, 22, 0.36)'
              : 'rgba(10, 14, 22, 0.24)',
            backgroundImage: 'none',
            backdropFilter: hasVideoTrack
              ? 'blur(12px) saturate(120%)'
              : 'blur(10px) saturate(125%)',
            WebkitBackdropFilter: hasVideoTrack
              ? 'blur(12px) saturate(120%)'
              : 'blur(10px) saturate(125%)',
            border: { xs: 'none', sm: '1px solid rgba(255, 255, 255, 0.18)' },
            boxShadow: {
              xs: 'none',
              sm: '0 12px 40px rgba(0, 0, 0, 0.28)',
            },
            color: '#f5f7fa',
            borderRadius: { xs: 0, sm: 3 },
            overflow: 'hidden',
            height: { xs: 'var(--App-height-xs)', sm: 'auto' },
            minHeight: { xs: 'var(--App-height-xs)', sm: '34rem' },
            m: { xs: 0, sm: 2 },
            width: { xs: '100%', sm: undefined },
            maxHeight: { xs: 'var(--App-height-xs)', sm: '90vh' },
          },
        },
      }}
    >
      <DialogContent
        sx={{
          p: { xs: 2, sm: 2.5 },
          display: 'flex',
          flexDirection: 'column',
          gap: { xs: 1.5, sm: 2 },
          height: '100%',
        }}
      >
        {/* Top bar */}
        <Stack
          direction="row"
          sx={{ justifyContent: 'space-between', alignItems: 'center' }}
        >
          <Stack direction="row" spacing={1} sx={{ alignItems: 'center' }}>
            <Typography
              variant="h6"
              noWrap
              sx={{
                color: '#fff',
                textShadow: '0 1px 4px rgba(0, 0, 0, 0.55)',
              }}
            >
              {nickname}
            </Typography>
            <Chip
              size="small"
              color={
                phase === 'connected'
                  ? 'success'
                  : phase === 'error'
                    ? 'error'
                    : 'warning'
              }
              label={
                phase === 'connected'
                  ? formatElapsed(elapsedSeconds)
                  : phase === 'connecting'
                    ? t('Connecting...')
                    : phase === 'reconnecting'
                      ? t('Reconnecting...')
                      : phase === 'error'
                        ? t('Error')
                        : t('Ended')
              }
            />
          </Stack>
          {admission && (
            <Stack direction="row" spacing={0.5}>
              <Chip
                size="small"
                variant="outlined"
                sx={{
                  color: 'rgba(255,255,255,0.9)',
                  bgcolor: 'rgba(10, 14, 22, 0.28)',
                  borderColor: 'rgba(255,255,255,0.28)',
                }}
                label={admission.provider}
              />
              <Chip
                size="small"
                variant="outlined"
                sx={{
                  color: 'rgba(255,255,255,0.9)',
                  bgcolor: 'rgba(10, 14, 22, 0.28)',
                  borderColor: 'rgba(255,255,255,0.28)',
                }}
                label={
                  admission.billingMode === 'CHATTER_BYOK'
                    ? t('BYOK')
                    : t('Trial')
                }
              />
            </Stack>
          )}
        </Stack>

        {quotaWarning !== null && (
          <Alert severity="warning" variant="filled">
            {t(
              'Live trial quota is almost exhausted ({{seconds}}s remaining).',
              { seconds: quotaWarning }
            )}
          </Alert>
        )}

        {error && (
          <Alert
            severity="error"
            variant="filled"
            action={
              error.code === 'LIVE_VIDEO_REQUIRES_BYOK' &&
              activeMode === 'video' ? (
                <Button
                  color="inherit"
                  size="small"
                  onClick={() => {
                    setError(null);
                    setActiveMode('audio');
                  }}
                >
                  {t('Switch to Audio')}
                </Button>
              ) : undefined
            }
          >
            {error.message}
          </Alert>
        )}

        {/* Main stage: Video preview or Voice avatar */}
        <Box
          sx={{
            flex: 1,
            minHeight: { xs: '10rem', sm: '14rem' },
            position: 'relative',
            borderRadius: 2.5,
            overflow: 'hidden',
            bgcolor: hasVideoTrack ? 'rgba(0, 0, 0, 0.16)' : 'transparent',
            border: hasVideoTrack
              ? '1px solid rgba(255, 255, 255, 0.14)'
              : 'none',
            display: 'flex',
            flexDirection: 'column',
            alignItems: 'center',
            justifyContent: 'center',
            p: hasVideoTrack ? 1.5 : 2,
          }}
        >
          {hasVideoTrack ? (
            <Box
              component="video"
              ref={videoPreviewRef}
              autoPlay
              muted
              playsInline
              sx={{
                width: '100%',
                height: '100%',
                maxHeight: '22rem',
                objectFit: 'cover',
                borderRadius: 2,
              }}
            />
          ) : (
            <Stack spacing={2} sx={{ alignItems: 'center' }}>
              <Box
                sx={{
                  p: 0.75,
                  borderRadius: '50%',
                  border: '3px solid',
                  borderColor: assistantSpeaking
                    ? '#4caf50'
                    : phase === 'connected'
                      ? 'rgba(255,255,255,0.35)'
                      : 'transparent',
                  transition: 'border-color 0.25s ease, transform 0.25s ease',
                  transform: assistantSpeaking ? 'scale(1.05)' : 'scale(1)',
                }}
              >
                <Avatar
                  src={sender?.avatar}
                  alt={nickname}
                  sx={{ width: 112, height: 112, fontSize: '2.5rem' }}
                >
                  {nickname?.slice(0, 1)}
                </Avatar>
              </Box>
              {phase === 'connecting' ? (
                <Stack direction="row" spacing={1} sx={{ alignItems: 'center' }}>
                  <CircularProgress size={18} color="inherit" />
                  <Typography
                    variant="body2"
                    sx={{
                      color: 'rgba(255,255,255,0.9)',
                      textShadow: '0 1px 4px rgba(0, 0, 0, 0.6)',
                    }}
                  >
                    {t('Connecting realtime audio...')}
                  </Typography>
                </Stack>
              ) : (
                <Typography
                  variant="body2"
                  sx={{
                    color: 'rgba(255,255,255,0.9)',
                    textShadow: '0 1px 4px rgba(0, 0, 0, 0.6)',
                  }}
                >
                  {assistantSpeaking
                    ? t('Speaking...')
                    : muted
                      ? t('Microphone muted')
                      : phase === 'connected'
                        ? t('Listening...')
                        : ''}
                </Typography>
              )}
            </Stack>
          )}
        </Box>

        {/* Live captions */}
        {captions.length > 0 && (
          <Paper
            variant="outlined"
            sx={{
              bgcolor: hasVideoTrack
                ? 'rgba(10, 14, 22, 0.34)'
                : 'rgba(10, 14, 22, 0.22)',
              backgroundImage: 'none',
              backdropFilter: hasVideoTrack ? 'blur(10px)' : 'blur(8px)',
              WebkitBackdropFilter: hasVideoTrack ? 'blur(10px)' : 'blur(8px)',
              borderColor: 'rgba(255, 255, 255, 0.16)',
              py: 1.25,
              px: 1.5,
              overflow: 'hidden',
              borderRadius: 2,
            }}
          >
            <Stack
              spacing={0.5}
              sx={{
                maxHeight: '6.5rem',
                overflowY: 'auto',
              }}
            >
              {captions.map((cap) => (
                <Typography
                  key={cap.id}
                  variant="body2"
                  sx={{
                    color:
                      cap.role === 'user'
                        ? '#90caf9'
                        : 'rgba(255,255,255,0.95)',
                    textShadow: '0 1px 3px rgba(0, 0, 0, 0.55)',
                  }}
                >
                  <strong>
                    {cap.role === 'user' ? t('You') : nickname}:{' '}
                  </strong>
                  {cap.text}
                </Typography>
              ))}
              <div ref={captionsEndRef} />
            </Stack>
          </Paper>
        )}

        {/* Controls bar */}
        <Stack
          direction="row"
          spacing={1.5}
          sx={{
            justifyContent: 'center',
            alignItems: 'center',
            pt: 1,
            flexWrap: 'wrap',
          }}
        >
          <Tooltip title={muted ? t('Unmute') : t('Mute')}>
            <IconButton
              disabled={phase !== 'connected'}
              onClick={() => void handleToggleMute()}
              sx={{
                bgcolor: muted ? '#ed6c02' : 'rgba(10, 14, 22, 0.36)',
                border: '1px solid rgba(255, 255, 255, 0.22)',
                backdropFilter: 'blur(8px)',
                WebkitBackdropFilter: 'blur(8px)',
                color: '#fff',
                '&:hover': {
                  bgcolor: muted ? '#e65100' : 'rgba(10, 14, 22, 0.52)',
                },
              }}
            >
              {muted ? <MicOffRounded /> : <MicRounded />}
            </IconButton>
          </Tooltip>

          <Tooltip title={t('Interrupt / Stop speaking')}>
            <IconButton
              disabled={phase !== 'connected'}
              onClick={() => void handleStopPlayback()}
              sx={{
                bgcolor: 'rgba(10, 14, 22, 0.36)',
                border: '1px solid rgba(255, 255, 255, 0.22)',
                backdropFilter: 'blur(8px)',
                WebkitBackdropFilter: 'blur(8px)',
                color: '#fff',
                '&:hover': { bgcolor: 'rgba(10, 14, 22, 0.52)' },
              }}
            >
              <StopCircleRounded />
            </IconButton>
          </Tooltip>

          {canUseVideo && (
            <Tooltip title={videoOn ? t('Turn camera off') : t('Turn camera on')}>
              <IconButton
                disabled={phase !== 'connected'}
                onClick={() => void handleToggleVideo()}
                sx={{
                  bgcolor: videoOn ? '#1976d2' : 'rgba(10, 14, 22, 0.36)',
                  border: '1px solid rgba(255, 255, 255, 0.22)',
                  backdropFilter: 'blur(8px)',
                  WebkitBackdropFilter: 'blur(8px)',
                  color: '#fff',
                  '&:hover': {
                    bgcolor: videoOn ? '#1565c0' : 'rgba(10, 14, 22, 0.52)',
                  },
                }}
              >
                {videoOn ? <VideocamRounded /> : <VideocamOffRounded />}
              </IconButton>
            </Tooltip>
          )}

          {videoOn && (
            <Tooltip title={t('Switch camera')}>
              <IconButton
                disabled={phase !== 'connected'}
                onClick={() => void handleFlipCamera()}
                sx={{
                  bgcolor: 'rgba(10, 14, 22, 0.36)',
                  border: '1px solid rgba(255, 255, 255, 0.22)',
                  backdropFilter: 'blur(8px)',
                  WebkitBackdropFilter: 'blur(8px)',
                  color: '#fff',
                  '&:hover': { bgcolor: 'rgba(10, 14, 22, 0.52)' },
                }}
              >
                <CameraswitchRounded />
              </IconButton>
            </Tooltip>
          )}

          {canUseScreen && (
            <Tooltip
              title={screenOn ? t('Stop screen share') : t('Share screen')}
            >
              <IconButton
                disabled={phase !== 'connected'}
                onClick={() => void handleToggleScreen()}
                sx={{
                  bgcolor: screenOn ? '#1976d2' : 'rgba(10, 14, 22, 0.36)',
                  border: '1px solid rgba(255, 255, 255, 0.22)',
                  backdropFilter: 'blur(8px)',
                  WebkitBackdropFilter: 'blur(8px)',
                  color: '#fff',
                  '&:hover': {
                    bgcolor: screenOn ? '#1565c0' : 'rgba(10, 14, 22, 0.52)',
                  },
                }}
              >
                {screenOn ? (
                  <StopScreenShareRounded />
                ) : (
                  <ScreenShareRounded />
                )}
              </IconButton>
            </Tooltip>
          )}

          <Tooltip title={t('End call')}>
            <IconButton
              onClick={() => void handleHangup()}
              sx={{
                bgcolor: '#d32f2f',
                color: '#fff',
                width: 52,
                height: 52,
                '&:hover': { bgcolor: '#b71c1c' },
              }}
            >
              <CallEndRounded />
            </IconButton>
          </Tooltip>
        </Stack>
      </DialogContent>
    </Dialog>
  );
}

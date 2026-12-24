/* eslint-disable prettier/prettier */
import { Fragment, forwardRef, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import {
  Box,
  BoxProps,
  Button,
  Chip,
  IconButton,
  Stack,
  Typography,
  styled,
} from '@mui/material';
import { CharacterSummaryDTO, ChatCreateDTO } from 'freechat-sdk';
import {
  FlexBox,
  GridBox,
  LinePlaceholder,
  SummaryTypography,
} from '..';
import { getSenderName } from '../../libs/chat_utils';
import {
  useErrorMessageBusContext,
  useFreeChatApiContext,
  useMetaInfoContext,
} from '../../contexts';
import { CallRounded, Telegram, VideocamRounded } from '@mui/icons-material';

type CharacterRecommendationPosterProps = BoxProps & {
  record?: CharacterSummaryDTO;
  maxDescriptionLines?: number;
  disabled?: boolean;
};

const StyledGridBox = styled(GridBox)(({ theme }) => ({
  display: 'grid',
  padding: theme.spacing(4),
  alignItems: 'flex-start',
  gridTemplateColumns: '70% 30%',
  position: 'relative',
  overflow: 'hidden',
  borderRadius: theme.spacing(0.5),
  backgroundSize: 'cover',
  backgroundPosition: 'center',
  backgroundRepeat: 'no-repeat',
}));

const StyledVideo = styled('video')({
  position: 'absolute',
  top: 0,
  left: 0,
  width: '100%',
  height: '100%',
  objectFit: 'cover',
  zIndex: -1,
});

const StyledButton = styled(Button)(({ theme }) => ({
  marginTop: 'auto',
  marginLeft: theme.spacing(1),
  display: 'flex',
  padding: theme.spacing(1.25, 2),
  border: '1px solid white',
  borderRadius: theme.shape.borderRadius,
  backdropFilter: 'blur(3px)',
}));

const CharacterRecommendationPoster = forwardRef<
  HTMLDivElement,
  CharacterRecommendationPosterProps
>((props, ref) => {
  const {
    record,
    maxDescriptionLines = 3,
    disabled = false,
    sx,
    ...others
  } = props;
  const navigate = useNavigate();
  const { isAuthorized } = useMetaInfoContext();
  const { accountApi, chatApi, interactiveStatisticsApi } =
    useFreeChatApiContext();
  const { handleError } = useErrorMessageBusContext();

  const [isHovered, setIsHovered] = useState(false);
  const [isVideoLoaded, setIsVideoLoaded] = useState(false);

  const nickname = getSenderName(record);

  function handleView(
    record?: CharacterSummaryDTO,
    liveMode?: 'audio' | 'video'
  ): void {
    if (!isAuthorized()) {
      navigate('/w/login');
      return;
    } else if (!record || !record.characterUid || !record.characterId) {
      return;
    }
    const querySuffix = liveMode ? `?live=${liveMode}` : '';

    interactiveStatisticsApi
      ?.increaseStatistic('character', record.characterUid, 'view_count')
      .finally(() => {
        chatApi
          ?.getDefaultChatId(record.characterUid as string)
          .then((resp) => {
            navigate(`/w/chat/${resp}${querySuffix}`);
          })
          .catch(() => {
            accountApi
              ?.getUserDetails()
              .then((userDetails) => {
                const request = new ChatCreateDTO();
                request.userNickname =
                  userDetails.nickname ?? userDetails.username;
                request.userProfile = userDetails.profile;
                request.characterNickname = record.nickname ?? record.name;
                request.characterUid = record.characterUid as string;
                request.about = record.defaultScene;

                chatApi
                  .startChat(request)
                  .then((chatId) => {
                    navigate(`/w/chat/${chatId}${querySuffix}`);
                  })
                  .catch(handleError);
              })
              .catch(handleError);
          });
      });
  }

  return (
    <Fragment>
      <StyledGridBox
        ref={ref}
        sx={{
          display: disabled ? 'none' : 'grid',
          backgroundImage: (!record?.video || !isVideoLoaded) ? `url(${record?.picture})` : 'none',
          ...sx,
        }}
        onMouseEnter={() => setIsHovered(true)}
        onMouseLeave={() => setIsHovered(false)}
        {...others}
      >
        {record?.video && (
          <StyledVideo
            src={record.video}
            autoPlay
            muted
            loop
            playsInline
            onLoadedData={() => setIsVideoLoaded(true)}
          />
        )}
        <Stack
          sx={{
            gap: 1,
            alignItems: 'flex-start',
            height: '100%',
          }}
        >
          <Stack direction="row" sx={{ alignItems: 'center', gap: 1 }}>
            <Box
              sx={{
                borderRadius: 3,
                bgcolor: 'transparent',
                backdropFilter: 'blur(3px)',
                px: 1,
              }}
            >
              <Typography
                variant="h3"
                sx={{
                  color: 'white',
                  WebkitTextStroke: '1px gray',
                  textShadow: `
                  -1px -1px 0 gray,
                  1px -1px 0 gray,
                  -1px  1px 0 gray,
                  1px  1px 0 gray
                `,
                }}
              >
                {nickname}
              </Typography>
            </Box>

            {record?.isLiveEnabled && (
              <IconButton
                size="large"
                aria-label="Voice call"
                sx={{
                  bgcolor: 'rgba(0 0 0 / 0.35)',
                  backdropFilter: 'blur(4px)',
                  '&:hover': { bgcolor: 'rgba(0 0 0 / 0.55)' },
                }}
                onClick={(event) => {
                  event.stopPropagation();
                  handleView(record, 'audio');
                }}
              >
                <CallRounded sx={{ fontSize: '2.2rem', color: 'white' }} />
              </IconButton>
            )}

            {record?.isLiveEnabled && record?.liveVideoEnabled && (
              <IconButton
                size="large"
                aria-label="Video call"
                sx={{
                  bgcolor: 'rgba(0 0 0 / 0.35)',
                  backdropFilter: 'blur(4px)',
                  '&:hover': { bgcolor: 'rgba(0 0 0 / 0.55)' },
                }}
                onClick={(event) => {
                  event.stopPropagation();
                  handleView(record, 'video');
                }}
              >
                <VideocamRounded sx={{ fontSize: '2.2rem', color: 'white' }} />
              </IconButton>
            )}

            {record?.telegramUrl && (
              <IconButton
                size="large"
                onClick={(event) => {
                  event.stopPropagation();
                  window.open(
                    record.telegramUrl as string,
                    '_blank',
                    'noopener,noreferrer',
                  );
                }}
              >
                <Telegram sx={{ fontSize: '3rem', color: 'white' }} />
              </IconButton>
            )}
          </Stack>

          <FlexBox>
            {record?.tags &&
              record.tags.length > 0 &&
              record.tags.map((tag, index) => (
                <Chip
                  variant="filled"
                  color="success"
                  key={`tag-${tag}-${index}`}
                  label={tag}
                  size="small"
                  sx={{
                    opacity: 0.8,
                  }}
                />
              ))}
          </FlexBox>

          <LinePlaceholder />

          <Stack sx={{ justifyContent: 'center' }}>
            <Box
              sx={{
                overflow: 'hidden',
                borderRadius: 3,
                background: 'rgba(0 0 0 / 0.4)',
                backdropFilter: 'blur(10px)',
                p: 1,
              }}
            >
              <SummaryTypography
                variant="body1"
                sx={{
                  color: 'white',
                  transition: 'transform 0.4s, box-shadow 0.4s',
                  maxHeight: '100%',
                  minHeight: '1.5rem',
                  WebkitLineClamp: maxDescriptionLines,
                }}
              >
                {record?.description}
              </SummaryTypography>
            </Box>
          </Stack>

          <StyledButton
            sx={{
              borderTopLeftRadius:
                record?.greeting && !isHovered ? 0 : '16px',
              borderTopRightRadius: '16px',
              borderBottomLeftRadius:
                record?.greeting && !isHovered ? '16px' : 0,
              borderBottomRightRadius: '16px',
              background:
                record?.greeting && !isHovered ? '#000000C0' : '#0B6BCBC0',
            }}
            onClick={() => handleView(record)}
          >
            <Typography
              variant="body1"
              sx={{ color: 'white', whiteSpace: 'pre-wrap' }}
            >
              {isHovered
                ? record?.lang === 'zh'
                  ? '聊一聊'
                  : 'have a chat'
                : record?.greeting}
            </Typography>
          </StyledButton>
        </Stack>
      </StyledGridBox>
    </Fragment>
  );
});

CharacterRecommendationPoster.displayName = 'CharacterRecommendationPoster';

export default CharacterRecommendationPoster;

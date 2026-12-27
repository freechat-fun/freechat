import { forwardRef, useCallback, useEffect, useRef, useState } from 'react';
import { useTranslation } from 'react-i18next';
import { useNavigate } from 'react-router-dom';
import {
  useErrorMessageBusContext,
  useFreeChatApiContext,
  useMetaInfoContext,
} from '../../contexts';
import {
  FlexBox,
  ConfirmModal,
  InfoCardCover,
  InfoSearchbar,
  LinePlaceholder,
  StyledStack,
  SummaryTypography,
} from '../../components';
import {
  CharacterCreateDTO,
  CharacterQueryDTO,
  CharacterQueryWhere,
  CharacterSummaryDTO,
  ChatCreateDTO,
} from 'freechat-sdk';
import {
  Avatar,
  Box,
  Button,
  ButtonGroup,
  Chip,
  Alert,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  DialogContentText,
  FormControl,
  FormHelperText,
  IconButton,
  TextField,
  Typography,
} from '@mui/material';
import { SxProps, Theme } from '@mui/material/styles';
import {
  AddCircleRounded,
  CallRounded,
  DeleteForeverRounded,
  ImportExportRounded,
  InfoOutlined,
  KeyboardArrowLeftRounded,
  KeyboardArrowRightRounded,
  SaveAltRounded,
  SmsRounded,
  VideocamRounded,
} from '@mui/icons-material';
import { Transition } from 'react-transition-group';
import { getDateLabel } from '../../libs/date_utils';
import {
  defaultTransitionInterval,
  defaultTransitionSetting,
  initTransitionSequence,
  transitionStyles,
} from '../../libs/ui_utils';
import { i18nConfig } from '../../configs/i18n-config';
import CharacterExportDialog from '../../components/character/CharacterExportDialog';
import { normalizeConnectorError } from '../../libs/connector_utils';

let idCounter = 0;

type RecordCardProps = {
  record: CharacterSummaryDTO;
  onCall?: () => void;
  onVideoCall?: () => void;
  onView: () => void;
  onEdit: () => void;
  onDownload: () => void;
  onDelete: () => void;
  sx?: SxProps<Theme>;
};

const RecordCard = forwardRef<HTMLDivElement, RecordCardProps>((props, ref) => {
  const { record, onCall, onVideoCall, onView, onEdit, onDownload, onDelete, sx } =
    props;
  const { t, i18n } = useTranslation();

  const characterName = record.nickname ?? record.name;

  return (
    <StyledStack
      ref={ref}
      sx={{
        ...sx,
        position: 'relative',
        width: '100%',
        overflow: 'hidden',
        gap: 1,
        boxShadow: 0,
        backgroundColor: 'background.paper',
        '&:hover, &:focus-within': {
          boxShadow: 0,
        },
        m: 0,
      }}
    >
      <FlexBox>
        <Avatar alt={characterName} src={record.avatar}>
          {characterName}
        </Avatar>
        <Typography
          variant="h6"
          sx={{
            ...sx,
            whiteSpace: 'nowrap',
            overflow: 'hidden',
            textOverflow: 'ellipsis',
            maxWidth: '20rem',
          }}
        >
          {record.name}
        </Typography>
      </FlexBox>
      <Box
        sx={{
          ...sx,
          display: 'flex',
          justifyContent: 'space-between',
          alignItems: 'center',
        }}
      >
        <Typography variant="body2" color="text.secondary">
          {getDateLabel(record.gmtModified || new Date(0), i18n.language)}
        </Typography>
        <Typography
          variant="body2"
          color={
            record.visibility === 'public' ? 'success.main' : 'warning.main'
          }
        >
          {record.visibility === 'public' ? t('public') : t('private')}
        </Typography>
      </Box>
      <Box
        sx={{
          ...sx,
          display: 'flex',
          justifyContent: 'start',
          alignItems: 'center',
          gap: 2,
        }}
      >
        <Chip
          label={`v${record.version}`}
          color="success"
          variant="outlined"
          size="small"
        />
        {record.isLiveEnabled && (
          <Chip
            icon={<CallRounded fontSize="small" />}
            label="Voice"
            color="primary"
            variant="outlined"
            size="small"
          />
        )}
        {record.isLiveEnabled && record.liveVideoEnabled && (
          <Chip
            icon={<VideocamRounded fontSize="small" />}
            label="Video"
            color="primary"
            variant="outlined"
            size="small"
          />
        )}
      </Box>
      <SummaryTypography>{record.description}</SummaryTypography>
      <LinePlaceholder spacing={2} />
      <InfoCardCover
        icons={{ view: SmsRounded }}
        onCall={record.isLiveEnabled ? onCall : undefined}
        onVideoCall={
          record.isLiveEnabled && record.liveVideoEnabled
            ? onVideoCall
            : undefined
        }
        onView={() => onView()}
        onEdit={() => onEdit()}
        onDownload={() => onDownload()}
        onDelete={() => onDelete()}
      />
    </StyledStack>
  );
});

RecordCard.displayName = 'Characters.RecordCard';

export default function Characters() {
  const navigate = useNavigate();
  const { t } = useTranslation(['character', 'connector']);
  const { accountApi, characterApi, chatApi } = useFreeChatApiContext();
  const { isGuest } = useMetaInfoContext();
  const { handleError } = useErrorMessageBusContext();
  const guestAccount = isGuest();

  const pageSize = 6;

  const [records, setRecords] = useState<CharacterSummaryDTO[]>([]);
  const [query, setQuery] = useState<CharacterQueryDTO>(defaultQuery(pageSize));
  const [page, setPage] = useState(0);
  const [total, setTotal] = useState(0);
  const [recordDeleted, setRecordDeleted] = useState<CharacterSummaryDTO>();

  const [editRecordName, setEditRecordName] = useState<string>();
  const [editRecordNameError, setEditRecordNameError] = useState(false);

  const [showCards, setShowCards] = useState(false);
  const [showCardsFinish, setShowCardsFinish] = useState(false);

  const [characterUploading, setCharacterUploading] = useState(false);
  const [recordExported, setRecordExported] = useState<CharacterSummaryDTO>();
  const [importWarning, setImportWarning] = useState(false);
  const [importErrorKey, setImportErrorKey] = useState<string>();
  const [importSucceeded, setImportSucceeded] = useState(false);

  const fileInputId = useRef(
    `character-configuration-input-${idCounter}`
  ).current;
  const fileInputRef = useRef<HTMLInputElement | null>(null);

  const cardRefs = useRef(
    Array.from({ length: pageSize }, () => ({
      current: null as HTMLDivElement | null,
    }))
  );

  const doSearch = useCallback(() => {
    characterApi
      ?.searchCharacterSummary(query)
      .then((resp) => {
        setRecords(resp);
        if (page === 0) {
          characterApi
            ?.countCharacters(query)
            .then(setTotal)
            .catch(handleError);
        }
      })
      .catch(handleError);
  }, [characterApi, handleError, page, query]);

  useEffect(() => {
    idCounter++;
    doSearch();
    return initTransitionSequence(setShowCards, setShowCardsFinish, pageSize);
  }, [doSearch]);

  function defaultQuery(limit: number): CharacterQueryDTO {
    const newQuery = new CharacterQueryDTO();
    newQuery.where = new CharacterQueryWhere();
    newQuery.pageSize = limit;
    newQuery.pageNum = 0;
    newQuery.orderBy = ['modifyTime'];

    return newQuery;
  }

  function handleSearch(text: string | undefined): void {
    const where = new CharacterQueryWhere();
    where.text = text;

    const newQuery = new CharacterQueryDTO();
    newQuery.where = where;
    newQuery.pageSize = pageSize;
    newQuery.pageNum = 0;
    newQuery.orderBy = ['modifyTime'];

    setPage(0);
    setQuery(newQuery);
  }

  function handleChangePage(newPage: number): void {
    const newQuery = new CharacterQueryDTO();
    newQuery.where = query?.where;
    newQuery.pageSize = query?.pageSize || pageSize;
    newQuery.orderBy = query?.orderBy;
    newQuery.pageNum = newPage;

    setPage(newPage);
    setQuery(newQuery);
  }

  function handleDelete(record: CharacterSummaryDTO | undefined): void {
    if (record?.name) {
      characterApi
        ?.deleteCharacterByName(record.name)
        .then(() => doSearch())
        .catch(handleError);
    }
    setRecordDeleted(undefined);
  }

  function handleTryDelete(record: CharacterSummaryDTO): void {
    setRecordDeleted(record);
  }

  function handleView(
    record: CharacterSummaryDTO,
    liveMode?: 'audio' | 'video'
  ): void {
    if (record.characterUid) {
      const targetSuffix = liveMode ? `?live=${liveMode}` : '/debug';
      chatApi
        ?.getDefaultChatId(record.characterUid)
        .then((resp) => {
          navigate(`/w/chat/${resp}${targetSuffix}`);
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
                  navigate(`/w/chat/${chatId}${targetSuffix}`);
                })
                .catch(handleError);
            })
            .catch(handleError);
        });
    }
  }

  function handleEdit(record: CharacterSummaryDTO): void {
    if (record.characterId) {
      navigate(`/w/character/edit/${record.characterId}`);
    }
  }

  function handleDownload(record: CharacterSummaryDTO): void {
    if (record.characterId) setRecordExported(record);
  }

  function handleNameChange(): void {
    if (editRecordNameError || !editRecordName) {
      return;
    }

    characterApi
      ?.existsCharacterName(editRecordName)
      .then((resp) => {
        if (!resp) {
          const request = new CharacterCreateDTO();
          request.lang = i18nConfig.defaultLocale;
          request.name = editRecordName;
          request.visibility = 'public';

          characterApi
            ?.createCharacter(request)
            .then((resp) => {
              if (resp) {
                navigate(`/w/character/edit/${resp}`);
              }
            })
            .catch(handleError);

          setEditRecordName(undefined);
        } else {
          setEditRecordNameError(true);
        }
      })
      .catch(handleError);
  }

  function handleConfFileChange(
    event: React.ChangeEvent<HTMLInputElement>
  ): void {
    const file = event.target.files && event.target.files[0];
    event.target.value = '';
    if (file && characterApi) {
      setCharacterUploading(true);
      setImportErrorKey(undefined);
      setImportSucceeded(false);
      characterApi
        .importCharacter(file)
        .then(() => {
          setImportSucceeded(true);
          doSearch();
        })
        .catch((reason: unknown) => {
          const error = normalizeConnectorError(reason);
          setImportErrorKey(
            error.known
              ? error.messageKey
              : 'Character import failed. Check the file and try again.'
          );
          if (error.code === 401)
            handleError({
              code: 401,
              message: t(error.messageKey, { ns: 'connector' }),
            });
        })
        .finally(() => setCharacterUploading(false));
    }
  }

  function handleConfFileModify(): void {
    if (fileInputRef.current) {
      fileInputRef.current.click();
    }
  }

  function getLabelDisplayedRowsTo(): number {
    const currentCount = (page + 1) * pageSize;
    return total === 0 && records.length > 0
      ? currentCount
      : Math.min(total, currentCount);
  }

  function labelDisplayedRows(from: number, to: number, count: number): string {
    return `${from}-${to} of ${to <= count ? count : `more than ${to}`}`;
  }

  return (
    <>
      <LinePlaceholder />
      <Box
        sx={{
          display: 'flex',
          flexDirection: 'row',
          justifyContent: 'space-between',
          alignItems: 'center',
        }}
      >
        <InfoSearchbar
          onSearch={handleSearch}
          sx={{ width: { sm: '420px' } }}
        />
        <TextField
          disabled={characterUploading}
          type="file"
          id={fileInputId}
          onChange={handleConfFileChange}
          sx={{ display: 'none' }}
          slotProps={{
            htmlInput: {
              ref: fileInputRef,
              accept: '*/tar.gz',
            },
          }}
        />
        <ButtonGroup
          size="small"
          variant="contained"
          sx={{
            borderRadius: '16px',
            mb: 0.5,
            mr: 2,
          }}
        >
          <Button
            disabled={characterUploading || guestAccount}
            startIcon={<AddCircleRounded />}
            onClick={() => setEditRecordName('untitled')}
            sx={{
              borderRadius: '16px',
            }}
          >
            {t('button:Create')}
          </Button>
          <Button
            disabled={characterUploading || guestAccount}
            startIcon={<ImportExportRounded />}
            onClick={() => setImportWarning(true)}
            sx={{ borderRadius: '16px' }}
          >
            {t('button:Import')}
          </Button>
        </ButtonGroup>
      </Box>
      <LinePlaceholder />
      {guestAccount && (
        <Alert severity="info" sx={{ mb: 2 }}>
          {t(
            'Guest accounts cannot create or publish characters. Please sign in with a registered account.'
          )}
        </Alert>
      )}
      {importSucceeded && (
        <Alert
          severity="info"
          sx={{ mb: 2 }}
          onClose={() => setImportSucceeded(false)}
        >
          {t(
            'Character imported. Before use, check model credentials and user-level dependencies (Skills and named keys), review any imported connectors, and rebuild knowledge indexes.',
            { ns: 'connector' }
          )}
        </Alert>
      )}
      {importErrorKey && (
        <Alert severity="error" sx={{ mb: 2 }}>
          {t(importErrorKey, { ns: 'connector' })}
        </Alert>
      )}
      <Box
        sx={{
          display: 'grid',
          gridTemplateColumns: 'repeat(auto-fill, minmax(320px, 1fr))',
          maxWidth: 1344,
          gap: 3,
        }}
      >
        {records.map((record, index) => (
          <Transition
            in={showCards}
            timeout={index * defaultTransitionInterval}
            unmountOnExit
            key={`transition-${index}`}
            nodeRef={cardRefs.current[index]}
          >
            {(state) => (
              <RecordCard
                key={record.characterId}
                ref={cardRefs.current[index]}
                record={record}
                onCall={() => handleView(record, 'audio')}
                onVideoCall={() => handleView(record, 'video')}
                onView={() => handleView(record)}
                onEdit={() => handleEdit(record)}
                onDownload={() => handleDownload(record)}
                onDelete={() => handleTryDelete(record)}
                sx={{
                  transition: defaultTransitionSetting,
                  ...transitionStyles[state],
                }}
              />
            )}
          </Transition>
        ))}
      </Box>
      <Box
        sx={{
          opacity: showCardsFinish ? 1 : 0,
          display: 'flex',
          justifyContent: 'end',
          alignItems: 'center',
          gap: 1,
          mt: 2,
        }}
      >
        <Chip
          label={labelDisplayedRows(
            records.length === 0 ? 0 : page * pageSize + 1,
            getLabelDisplayedRowsTo(),
            total
          )}
          variant="outlined"
          sx={{ mr: 1.5 }}
        />
        <IconButton
          size="small"
          color="default"
          disabled={page === 0}
          onClick={() => handleChangePage(page - 1)}
          sx={{
            bgcolor: 'background.paper',
            border: '1px solid',
            borderColor: 'divider',
          }}
        >
          <KeyboardArrowLeftRounded />
        </IconButton>
        <IconButton
          size="small"
          color="default"
          disabled={
            records.length !== -1 ? (1 + page) * pageSize >= total : false
          }
          onClick={() => handleChangePage(page + 1)}
          sx={{
            bgcolor: 'background.paper',
            border: '1px solid',
            borderColor: 'divider',
          }}
        >
          <KeyboardArrowRightRounded />
        </IconButton>
      </Box>

      {recordExported?.characterId && (
        <CharacterExportDialog
          characterId={recordExported.characterId}
          onClose={() => setRecordExported(undefined)}
        />
      )}
      <Dialog
        open={importWarning}
        onClose={() => setImportWarning(false)}
        fullWidth
        maxWidth="sm"
      >
        <DialogTitle>{t('connector:Import character')}</DialogTitle>
        <DialogContent>
          <Typography variant="body2" sx={{ mb: 2 }}>
            {t(
              'Only published content is transferred. Character and prompt drafts, credentials, user-level Skills and named key settings are not included.',
              { ns: 'connector' }
            )}
          </Typography>
          <Alert severity="warning">
            {t(
              'Imported connectors are private inactive copies owned by the importing user. Review and configure them before use; existing IDs and credentials are never reused across accounts.',
              { ns: 'connector' }
            )}
          </Alert>
        </DialogContent>
        <DialogActions>
          <Button onClick={() => setImportWarning(false)}>
            {t('button:Cancel')}
          </Button>
          <Button
            onClick={() => {
              setImportWarning(false);
              handleConfFileModify();
            }}
          >
            {t('connector:Choose file')}
          </Button>
        </DialogActions>
      </Dialog>
      <ConfirmModal
        open={!!recordDeleted}
        onClose={() => setRecordDeleted(undefined)}
        obj={recordDeleted}
        dialog={{
          color: 'error',
          title: t('Do you really want to delete this character?'),
        }}
        button={{
          color: 'error',
          text: t('button:Delete'),
          startIcon: <DeleteForeverRounded />,
        }}
        onConfirm={handleDelete}
      >
        <DialogContentText>{recordDeleted?.name}</DialogContentText>
      </ConfirmModal>

      <ConfirmModal
        open={editRecordName !== undefined}
        onClose={() => {
          setEditRecordNameError(false);
          setEditRecordName(undefined);
        }}
        dialog={{
          title: t('Please enter a new name'),
        }}
        button={{
          text: t('button:Create'),
          startIcon: <SaveAltRounded />,
        }}
        onConfirm={handleNameChange}
      >
        <Box
          sx={{
            display: 'flex',
            flexDirection: 'column',
            justifyContent: 'flex-start',
            alignItems: 'flex-start',
            gap: 0.5,
          }}
        >
          <FormControl error={editRecordNameError}>
            <TextField
              name="RecordName"
              value={editRecordName}
              onChange={(event: React.ChangeEvent<HTMLInputElement>) => {
                setEditRecordName(event.target.value);
                setEditRecordNameError(false);
              }}
              size="small"
            />
            {editRecordNameError && (
              <FormHelperText>
                <InfoOutlined />
                {t('Name already exists!')}
              </FormHelperText>
            )}
          </FormControl>
        </Box>
      </ConfirmModal>
    </>
  );
}

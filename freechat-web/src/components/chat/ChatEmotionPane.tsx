import { useTranslation } from 'react-i18next';
import { Box, Chip, LinearProgress, Stack, Typography } from '@mui/material';
import {
  FavoriteRounded,
  ShieldRounded,
  WarningAmberRounded,
} from '@mui/icons-material';

export type ChatEmotionStateData = {
  chatId?: string;
  status?: 'INITIAL' | 'READY' | 'DEGRADED' | string;
  generation?: number;
  version?: number;
  roleProfileId?: string;
  turnIndex?: number;
  lastCommittedMessageId?: number;
  lastTurnAt?: string;
  dopamine?: number;
  cortisol?: number;
  oxytocin?: number;
  arousal?: number;
  attachmentGap?: number;
  selfWorth?: number;
  bondStage?: string;
  primaryImbalanceKey?: string;
  activeDriveCode?: string;
  boundaryGuardLevel?: string;
  guidanceLang?: string;
  displayExplanation?: string;
  stimulusInterpretation?: string;
  lastEncodeStatus?: string;
  safetyIntercepted?: boolean;
};

type ChatEmotionPaneProps = {
  state: ChatEmotionStateData;
};

type HormoneBarSpec = {
  key: keyof Pick<
    ChatEmotionStateData,
    | 'dopamine'
    | 'cortisol'
    | 'oxytocin'
    | 'arousal'
    | 'attachmentGap'
    | 'selfWorth'
  >;
  labelKey: string;
  color: 'primary' | 'secondary' | 'success' | 'warning' | 'info' | 'error';
};

const HORMONE_BARS: HormoneBarSpec[] = [
  { key: 'dopamine', labelKey: 'Dopamine', color: 'primary' },
  { key: 'cortisol', labelKey: 'Cortisol / Stress', color: 'warning' },
  { key: 'oxytocin', labelKey: 'Oxytocin / Warmth', color: 'success' },
  { key: 'arousal', labelKey: 'Arousal', color: 'info' },
  { key: 'attachmentGap', labelKey: 'Attachment Gap', color: 'secondary' },
  { key: 'selfWorth', labelKey: 'Self-Worth', color: 'primary' },
];

function clamp01(value?: number): number {
  if (typeof value !== 'number' || Number.isNaN(value)) {
    return 0;
  }
  return Math.max(0, Math.min(1, value));
}

export default function ChatEmotionPane({ state }: ChatEmotionPaneProps) {
  const { t } = useTranslation(['chat', 'character']);

  const roleProfileLabel = (() => {
    switch (state.roleProfileId?.trim().toLowerCase()) {
      case 'upbeat_extrovert':
      case 'warm':
        return t('Expressive & Upbeat', { ns: 'character' });
      case 'slow_burn':
        return t('Slow-Burn & Devoted', { ns: 'character' });
      case 'calm_restrained':
      case 'direct':
      case 'balanced':
        return t('Calm & Restrained', { ns: 'character' });
      case 'sensitive_guarded':
      case 'direct_sensitive':
      case 'sensitive':
        return t('Sensitive & Guarded', { ns: 'character' });
      default:
        return undefined;
    }
  })();

  const bondLabel = (() => {
    switch (state.bondStage) {
      case 'DEEP_BOND':
        return t('Deep Bond');
      case 'FAMILIAR_CLOSENESS':
        return t('Familiar Friend');
      default:
        return t('Early Acquaintance');
    }
  })();

  const driveLabel = (() => {
    switch (state.activeDriveCode) {
      case 'SEEK_CONNECTION':
        return t('Seek Connection');
      case 'VENT_FATIGUE':
        return t('Vent Fatigue');
      case 'DEFEND_BOUNDARY':
        return t('Defend Boundary');
      case 'AMPLIFY_RESONANCE':
        return t('Amplify Resonance');
      case 'SOFTEN_RECONCILE':
        return t('Soften & Reconcile');
      case 'QUIET_COOLDOWN':
        return t('Quiet Cooldown');
      default:
        return t('Baseline Easy');
    }
  })();

  const guardColor: 'success' | 'warning' | 'error' =
    state.boundaryGuardLevel === 'FIRM_BOUNDARY'
      ? 'error'
      : state.boundaryGuardLevel === 'MILD_TENSION'
        ? 'warning'
        : 'success';

  const guardLabel = (() => {
    switch (state.boundaryGuardLevel) {
      case 'FIRM_BOUNDARY':
        return t('Firm Boundary');
      case 'MILD_TENSION':
        return t('Mild Tension');
      default:
        return t('Open');
    }
  })();

  return (
    <Stack spacing={1.5} data-testid="chat-emotion-pane">
      <Stack
        direction="row"
        useFlexGap
        spacing={1}
        sx={{
          alignItems: 'center',
          justifyContent: 'space-between',
          flexWrap: 'wrap',
        }}
      >
        <Stack direction="row" spacing={0.75} sx={{ alignItems: 'center' }}>
          <FavoriteRounded fontSize="small" color="primary" />
          <Typography variant="subtitle1" sx={{ fontWeight: 600 }}>
            {t('Emotion State')}
          </Typography>
        </Stack>
        <Stack
          direction="row"
          useFlexGap
          spacing={0.75}
          sx={{ alignItems: 'center', flexWrap: 'wrap' }}
        >
          {roleProfileLabel && (
            <Chip
              size="small"
              variant="outlined"
              label={roleProfileLabel}
              title={t('Personality Preset', { ns: 'character' })}
              data-testid="chat-emotion-role-profile"
            />
          )}
          {state.status === 'DEGRADED' && (
            <Chip
              size="small"
              variant="outlined"
              color="warning"
              icon={<WarningAmberRounded />}
              label={t('Degraded')}
            />
          )}
        </Stack>
      </Stack>

      <Stack
        direction="row"
        useFlexGap
        spacing={0.75}
        sx={{ flexWrap: 'wrap' }}
      >
        <Chip size="small" variant="outlined" label={bondLabel} />
        <Chip
          size="small"
          variant="outlined"
          color="primary"
          label={driveLabel}
        />
        <Chip
          size="small"
          variant="outlined"
          color={guardColor}
          icon={<ShieldRounded />}
          label={guardLabel}
        />
        {state.safetyIntercepted && (
          <Chip
            size="small"
            variant="filled"
            color="warning"
            label={t('Safety Guarded')}
          />
        )}
      </Stack>

      <Stack spacing={1.1}>
        {HORMONE_BARS.map(({ key, labelKey, color }) => {
          const val = clamp01(state[key]);
          const barColor = key === 'cortisol' && val >= 0.72 ? 'error' : color;
          return (
            <Box key={key}>
              <Stack
                direction="row"
                sx={{
                  justifyContent: 'space-between',
                  alignItems: 'center',
                  mb: 0.4,
                }}
              >
                <Typography variant="caption" color="text.secondary">
                  {t(labelKey)}
                </Typography>
                <Typography
                  variant="caption"
                  color="text.primary"
                  sx={{ fontVariantNumeric: 'tabular-nums', fontWeight: 500 }}
                >
                  {val.toFixed(2)}
                </Typography>
              </Stack>
              <LinearProgress
                variant="determinate"
                value={Math.round(val * 100)}
                color={barColor}
                sx={{
                  height: 6,
                  borderRadius: 3,
                  bgcolor: 'action.selected',
                }}
              />
            </Box>
          );
        })}
      </Stack>

      {state.displayExplanation && (
        <Box
          sx={{
            p: 1.5,
            borderRadius: 2,
            bgcolor: 'action.hover',
            border: '1px solid',
            borderColor: 'divider',
          }}
        >
          <Typography
            variant="caption"
            color="text.secondary"
            sx={{ display: 'block', mb: 0.5, fontWeight: 600 }}
          >
            {t('Emotion Explanation')}
          </Typography>
          <Typography
            variant="body2"
            color="text.primary"
            sx={{ whiteSpace: 'pre-line', lineHeight: 1.55 }}
          >
            {state.displayExplanation}
          </Typography>
        </Box>
      )}
    </Stack>
  );
}

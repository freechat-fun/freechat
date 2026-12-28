import { useState } from 'react';
import { useTranslation } from 'react-i18next';
import {
  Box,
  Button,
  Divider,
  FormControl,
  FormLabel,
  Link,
  Stack,
  Typography,
} from '@mui/material';
import { GitHub, Google } from '@mui/icons-material';
import { AliyunIcon } from '../../components/icon';
import { useErrorMessageBusContext, useMetaInfoContext } from '../../contexts';
import { UserFullDetailsDTO } from 'freechat-sdk';
import { TinyInput } from '../../components';

const GUEST_USERNAME_KEY = 'SignIn.guestUsername';
const GUEST_PASSWORD_KEY = 'SignIn.guestPassword';

function extractCsrfFromHtml(html: string): string | null {
  const match = html.match(/<meta\s+name="_csrf"\s+content="([^"]+)"/i);
  return match?.[1] ?? null;
}

export default function SignIn() {
  const { t } = useTranslation('sign-in');
  const { csrfToken, csrfHeaderName, registrations } = useMetaInfoContext();
  const { handleError } = useErrorMessageBusContext();

  const [guestSubmitting, setGuestSubmitting] = useState(false);

  const protocol = window.location.protocol;
  const host = window.location.hostname;
  const port = window.location.port;
  const credentialsMode: RequestCredentials =
    host === 'localhost' ? 'include' : 'same-origin';

  function toUrl(path: string): string {
    return `${protocol}//${host}${port ? `:${port}` : ''}${path}`;
  }

  function handleOAuth2Click(path: string): void {
    window.location.href = toUrl(path);
  }

  async function refreshCsrfToken(fallback: string): Promise<string> {
    try {
      const resp = await fetch('/w/login', {
        method: 'GET',
        credentials: credentialsMode,
      });
      if (resp.ok) {
        const fresh = extractCsrfFromHtml(await resp.text());
        if (fresh) {
          return fresh;
        }
      }
    } catch {
      // ignore refresh failures and fall back to existing token
    }
    return fallback;
  }

  async function submitPortalLogin(
    username: string,
    password: string,
    token: string
  ): Promise<{
    ok: boolean;
    status: number;
    redirectUrl?: string;
    nextCsrf?: string | null;
  }> {
    const body = new URLSearchParams({
      username,
      password,
      _csrf: token,
    });
    const resp = await fetch('/login', {
      method: 'POST',
      credentials: credentialsMode,
      headers: {
        'Content-Type': 'application/x-www-form-urlencoded',
      },
      body: body.toString(),
    });
    const finalPath = resp.url
      ? new URL(resp.url, window.location.origin).pathname
      : '';
    if (resp.ok && finalPath && !finalPath.startsWith('/w/login')) {
      return { ok: true, status: resp.status, redirectUrl: resp.url || '/w' };
    }
    let nextCsrf: string | null = null;
    try {
      nextCsrf = extractCsrfFromHtml(await resp.text());
    } catch {
      // ignore body parse errors
    }
    return { ok: false, status: resp.status, nextCsrf };
  }

  async function registerGuest(
    token: string,
    allowCsrfRetry: boolean = true
  ): Promise<{ userInfo: UserFullDetailsDTO | null; csrf: string }> {
    const resp = await fetch('/public/register/guest', {
      method: 'POST',
      credentials: credentialsMode,
      headers: {
        Accept: 'application/json',
        [csrfHeaderName]: token,
      },
    });
    if (resp.status === 403 && allowCsrfRetry) {
      const freshCsrf = await refreshCsrfToken(token);
      if (freshCsrf && freshCsrf !== token) {
        return registerGuest(freshCsrf, false);
      }
    }
    if (!resp.ok) {
      let detail = resp.statusText;
      try {
        const errJson = await resp.json();
        detail = errJson?.message || detail;
      } catch {
        // ignore non-json error bodies
      }
      handleError({
        code: resp.status,
        message:
          resp.status === 429
            ? t('Too many guests registered recently, please try again later')
            : detail || `HTTP ${resp.status}`,
      });
      return { userInfo: null, csrf: token };
    }
    return {
      userInfo: (await resp.json()) as UserFullDetailsDTO,
      csrf: token,
    };
  }

  async function handleGuestClick(): Promise<void> {
    if (guestSubmitting) {
      return;
    }
    setGuestSubmitting(true);
    try {
      let activeCsrf = csrfToken ?? '';
      const cachedUsername = localStorage.getItem(GUEST_USERNAME_KEY) ?? '';
      const cachedPassword = localStorage.getItem(GUEST_PASSWORD_KEY) ?? '';

      if (cachedUsername && cachedPassword) {
        let attempt = await submitPortalLogin(
          cachedUsername,
          cachedPassword,
          activeCsrf
        );
        if (!attempt.ok && attempt.status === 403) {
          activeCsrf = await refreshCsrfToken(activeCsrf);
          attempt = await submitPortalLogin(
            cachedUsername,
            cachedPassword,
            activeCsrf
          );
        }
        if (attempt.ok) {
          window.location.href = attempt.redirectUrl ?? '/w';
          return;
        }
        localStorage.removeItem(GUEST_USERNAME_KEY);
        localStorage.removeItem(GUEST_PASSWORD_KEY);
        if (attempt.nextCsrf) {
          activeCsrf = attempt.nextCsrf;
        }
      }

      const { userInfo, csrf } = await registerGuest(activeCsrf);
      activeCsrf = csrf;
      if (!userInfo?.username || !userInfo.password) {
        return;
      }

      localStorage.setItem(GUEST_USERNAME_KEY, userInfo.username);
      localStorage.setItem(GUEST_PASSWORD_KEY, userInfo.password);

      const loginResult = await submitPortalLogin(
        userInfo.username,
        userInfo.password,
        activeCsrf
      );
      if (loginResult.ok) {
        window.location.href = loginResult.redirectUrl ?? '/w';
        return;
      }

      localStorage.removeItem(GUEST_USERNAME_KEY);
      localStorage.removeItem(GUEST_PASSWORD_KEY);
      handleError({
        code: loginResult.status === 401 ? 400 : loginResult.status || -1,
        message: t('Failed to sign in as guest, please try again'),
      });
    } catch (error) {
      handleError(error);
    } finally {
      setGuestSubmitting(false);
    }
  }

  return (
    <Stack direction="row">
      <Box
        sx={[
          () => ({
            transition: 'width var(--Transition-duration)',
            transitionDelay: 'calc(var(--Transition-duration) + 0.1s)',
            zIndex: 1,
            display: 'flex',
            width: '100%',
            justifyContent: 'center',
            backdropFilter: 'blur(12px)',
            backgroundColor: 'rgba(255 255 255 / 0.2)',
            flexBasis: '50%',
          }),
          (theme) =>
            theme.applyStyles('dark', {
              backgroundColor: 'rgba(19 19 24 / 0.4)',
            }),
        ]}
      >
        <Box
          sx={{
            display: 'flex',
            flexDirection: 'column',
            minHeight: {
              xs: 'var(--App-height-xs)',
              sm: '100dvh',
            },
            maxWidth: '100%',
            px: 2,
          }}
        >
          <Box
            component="main"
            sx={{
              my: 'auto',
              py: 2,
              pb: 5,
              display: 'flex',
              flexDirection: 'column',
              gap: 2,
              width: 400,
              maxWidth: '100%',
              mx: 'auto',
              borderRadius: 'sm',
              '& form': {
                display: 'flex',
                flexDirection: 'column',
                gap: 2,
              },
            }}
          >
            <Stack spacing={4} sx={{ mb: 2 }}>
              <Stack spacing={1}>
                <Typography variant="h5" sx={{ fontWeight: 'bold' }}>
                  {t('Sign in')}
                </Typography>
              </Stack>

              {registrations?.includes('github') && (
                <Button
                  variant="contained"
                  color="inherit"
                  fullWidth
                  startIcon={<GitHub />}
                  onClick={() =>
                    handleOAuth2Click('/oauth2/authorization/github')
                  }
                  sx={{
                    backgroundColor: 'background.paper',
                  }}
                >
                  {t('Continue with GitHub')}
                </Button>
              )}

              {registrations?.includes('google') && (
                <Button
                  variant="contained"
                  color="inherit"
                  fullWidth
                  startIcon={<Google />}
                  onClick={() =>
                    handleOAuth2Click('/oauth2/authorization/google')
                  }
                  sx={{
                    backgroundColor: 'background.paper',
                  }}
                >
                  {t('Continue with Google')}
                </Button>
              )}

              {registrations?.includes('aliyun') && (
                <Button
                  variant="contained"
                  color="inherit"
                  fullWidth
                  startIcon={<AliyunIcon />}
                  onClick={() =>
                    handleOAuth2Click('/oauth2/authorization/aliyun')
                  }
                  sx={{
                    backgroundColor: 'background.paper',
                  }}
                >
                  {t('Continue with Aliyun')}
                </Button>
              )}

              {registrations.length > 0 && (
                <Divider sx={{ color: 'text.secondary' }}>{t('or')}</Divider>
              )}

              <form method="post" action="/login">
                <FormControl required fullWidth>
                  <FormLabel>{t('Username')}</FormLabel>
                  <TinyInput
                    type="text"
                    name="username"
                    fullWidth
                    slotProps={{
                      input: {
                        sx: {
                          size: 'small',
                        },
                      },
                    }}
                    sx={{
                      maxWidth: undefined,
                      backgroundColor: 'background.default',
                    }}
                  />
                </FormControl>
                <FormControl required fullWidth>
                  <FormLabel>{t('Password')}</FormLabel>
                  <TinyInput
                    type="password"
                    name="password"
                    fullWidth
                    slotProps={{
                      input: {
                        sx: {
                          size: 'small',
                        },
                      },
                    }}
                    sx={{
                      maxWidth: undefined,
                      backgroundColor: 'background.default',
                    }}
                  />
                </FormControl>
                <Stack spacing={4} sx={{ mt: 2 }}>
                  <Button type="submit" variant="contained" fullWidth>
                    {t('Sign in')}
                  </Button>
                </Stack>
                <input type="hidden" name="_csrf" value={csrfToken ?? ''} />
              </form>

              <Stack spacing={1} sx={{ alignItems: 'flex-start' }}>
                <Button
                  type="button"
                  variant="text"
                  color="primary"
                  disabled={guestSubmitting}
                  onClick={() => void handleGuestClick()}
                  sx={{
                    textDecoration: 'underline',
                    p: 0,
                    '&:hover': {
                      backgroundColor: 'transparent',
                    },
                  }}
                >
                  {t("I'm a guest")}
                </Button>
                <Typography
                  variant="body2"
                  sx={{
                    alignSelf: 'center',
                    fontSize: '14px',
                    color: 'gray',
                  }}
                >
                  {t('Your login constitutes acceptance of the ')}
                  <Link href="/privacy-policy" target="_blank">
                    {t('Privacy Policy')}
                  </Link>
                </Typography>
              </Stack>
            </Stack>
          </Box>
        </Box>
      </Box>
      <Box
        id="sign-in-cover"
        sx={[
          () => ({
            height: '100dvh',
            position: 'fixed',
            right: 0,
            top: 0,
            bottom: 0,
            left: 'clamp(0px, (100dvw - var(--Collapsed-breakpoint)) * 999, 100dvw - var(--Cover-width))',
            transition:
              'background-image var(--Transition-duration), left var(--Transition-duration) !important',
            transitionDelay: 'calc(var(--Transition-duration) + 0.1s)',
            backgroundSize: 'cover',
            backgroundPosition: 'center',
            backgroundRepeat: 'no-repeat',
            backgroundBlendMode: 'overlay',
            backgroundImage:
              'url(/img/sign_in_light.jpg), linear-gradient(to right, rgba(255,255,255,1) 0%, rgba(255,255,255,0) 100%)',
          }),
          (theme) =>
            theme.applyStyles('dark', {
              backgroundImage:
                'url(/img/sign_in_dark.jpg), linear-gradient(to right, rgba(0,0,0,1) 0%, rgba(0,0,0,0) 100%)',
            }),
        ]}
      />
    </Stack>
  );
}

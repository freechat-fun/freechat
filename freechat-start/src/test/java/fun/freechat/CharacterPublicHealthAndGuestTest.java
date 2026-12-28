package fun.freechat;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import fun.freechat.api.access.RoleBasedPermissionEvaluator;
import fun.freechat.api.dto.CharacterCreateDTO;
import fun.freechat.api.dto.CharacterQueryDTO;
import fun.freechat.api.dto.CharacterUpdateDTO;
import fun.freechat.api.dto.ConnectorWriteDTO;
import fun.freechat.api.dto.PromptAiParamDTO;
import fun.freechat.api.dto.PromptCreateDTO;
import fun.freechat.api.dto.SkillInstallDTO;
import fun.freechat.api.util.AccountUtils;
import fun.freechat.api.v3.CharacterApi;
import fun.freechat.api.v3.CharacterPublicApi;
import fun.freechat.api.v3.ConnectorApi;
import fun.freechat.api.v3.ConnectorTestApi;
import fun.freechat.api.v3.PromptApi;
import fun.freechat.api.v3.SkillApi;
import fun.freechat.model.User;
import fun.freechat.service.account.SysUserService;
import fun.freechat.service.character.CharacterService;
import fun.freechat.service.connectors.ConnectorCharacterPolicy;
import fun.freechat.service.connectors.ConnectorProbe;
import fun.freechat.service.connectors.ConnectorService;
import fun.freechat.service.enums.Visibility;
import fun.freechat.service.prompt.PromptService;
import fun.freechat.service.skills.SkillCharacterPolicy;
import fun.freechat.service.skills.SkillService;
import fun.freechat.service.tools.ToolRegistry;
import fun.freechat.service.tools.network.SkillSourceFetcher;
import fun.freechat.util.AuthorityUtils;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationContext;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

class CharacterPublicHealthAndGuestTest {

    @AfterEach
    void clearSecurity() {
        SecurityContextHolder.clearContext();
    }

    private static User authenticate(String userId, String username, String platform) {
        User user = new User().withUserId(userId).withUsername(username).withPlatform(platform);
        var auth = UsernamePasswordAuthenticationToken.authenticated(
                user, "pw", List.of(new SimpleGrantedAuthority(AuthorityUtils.USER)));
        SecurityContextHolder.getContext().setAuthentication(auth);
        return user;
    }

    private static CharacterApi buildCharacterApi(CharacterService service) {
        CharacterApi api = new CharacterApi();
        ReflectionTestUtils.setField(api, "characterService", service);
        ReflectionTestUtils.setField(api, "skillPolicy", mock(SkillCharacterPolicy.class));
        ReflectionTestUtils.setField(api, "connectorPolicy", mock(ConnectorCharacterPolicy.class));
        ReflectionTestUtils.setField(api, "toolRegistry", new ToolRegistry(List.of()));
        return api;
    }

    @Test
    void guestDetectionRecognizesPlatformAndUsernameSuffix() {
        assertTrue(AccountUtils.isGuest(new User().withPlatform("guest").withUsername("abc")));
        assertTrue(AccountUtils.isGuest(new User().withPlatform("GUEST").withUsername("abc")));
        assertTrue(AccountUtils.isGuest(new User().withPlatform("sys").withUsername("abc@guest")));
        assertFalse(AccountUtils.isGuest(new User().withPlatform("github").withUsername("alice@github")));
        assertFalse(AccountUtils.isGuest(null));
    }

    @Test
    void permissionEvaluatorDeniesGuestCharacterCreateAndPublicUpdate() {
        CharacterService characterService = mock(CharacterService.class);
        when(characterService.getOwner(10L)).thenReturn("guest-1");
        when(characterService.getOwner(11L)).thenReturn("user-1");

        ApplicationContext ctx = mock(ApplicationContext.class);
        when(ctx.getBean(CharacterService.class)).thenReturn(characterService);

        RoleBasedPermissionEvaluator evaluator = new RoleBasedPermissionEvaluator();
        evaluator.setApplicationContext(ctx);

        authenticate("guest-1", "g1@guest", "guest");
        var guestAuth = SecurityContextHolder.getContext().getAuthentication();
        assertFalse(evaluator.hasPermission(guestAuth, "private", "characterCreateOp"));
        assertFalse(evaluator.hasPermission(guestAuth, "public", "characterCreateOp"));
        assertFalse(evaluator.hasPermission(guestAuth, "10|public", "characterUpdateOp"));
        assertFalse(evaluator.hasPermission(guestAuth, "10|public_org", "characterUpdateOp"));
        assertTrue(evaluator.hasPermission(guestAuth, "10|private", "characterUpdateOp"));

        authenticate("user-1", "alice@github", "github");
        var userAuth = SecurityContextHolder.getContext().getAuthentication();
        assertTrue(evaluator.hasPermission(userAuth, "private", "characterCreateOp"));
        assertTrue(evaluator.hasPermission(userAuth, "11|public", "characterUpdateOp"));
    }

    @Test
    void characterApiBlocksGuestCreateCloneImportAndPublicPublish() {
        CharacterService service = mock(CharacterService.class);
        when(service.getUid(10L)).thenReturn("uid-10");
        CharacterApi api = buildCharacterApi(service);

        authenticate("guest-1", "g1@guest", "guest");

        ResponseStatusException createEx = assertThrows(
                ResponseStatusException.class,
                () -> api.create(CharacterCreateDTO.builder()
                        .name("Guest Char")
                        .visibility("private")
                        .build()));
        assertEquals(HttpStatus.FORBIDDEN, createEx.getStatusCode());

        ResponseStatusException cloneEx = assertThrows(ResponseStatusException.class, () -> api.clone(10L));
        assertEquals(HttpStatus.FORBIDDEN, cloneEx.getStatusCode());

        MockMultipartFile file = new MockMultipartFile("file", "char.tar.gz", "application/gzip", new byte[] {1, 2});
        ResponseStatusException importEx = assertThrows(
                ResponseStatusException.class, () -> api.importCharacter(new MockHttpServletRequest(), file));
        assertEquals(HttpStatus.FORBIDDEN, importEx.getStatusCode());

        ResponseStatusException publishEx =
                assertThrows(ResponseStatusException.class, () -> api.publish(10L, Optional.of("public")));
        assertEquals(HttpStatus.FORBIDDEN, publishEx.getStatusCode());

        ResponseStatusException defaultPublishEx =
                assertThrows(ResponseStatusException.class, () -> api.publish(10L, Optional.empty()));
        assertEquals(HttpStatus.FORBIDDEN, defaultPublishEx.getStatusCode());

        CharacterUpdateDTO publicUpdate = new CharacterUpdateDTO();
        publicUpdate.setVisibility("public");
        ResponseStatusException updateEx =
                assertThrows(ResponseStatusException.class, () -> api.update(10L, publicUpdate));
        assertEquals(HttpStatus.FORBIDDEN, updateEx.getStatusCode());

        verify(service, never()).create(any());
        verify(service, never()).publish(any(), any(), any());
        verify(service, never()).update(any());
    }

    @Test
    void characterApiRejectsPublicPublishWhenCharacterIsNotRunnable() {
        CharacterService service = mock(CharacterService.class);
        when(service.getUid(20L)).thenReturn("uid-20");
        when(service.findUnrunnableReason("uid-20"))
                .thenReturn(Optional.of("Character must have a default backend configured before publishing."));
        when(service.publish(eq(20L), eq(Visibility.PRIVATE), any())).thenReturn(21L);
        CharacterApi api = buildCharacterApi(service);

        authenticate("user-1", "alice@github", "github");

        // Publishing publicly without a valid default backend must fail with 400
        ResponseStatusException pubEx =
                assertThrows(ResponseStatusException.class, () -> api.publish(20L, Optional.of("public")));
        assertEquals(HttpStatus.BAD_REQUEST, pubEx.getStatusCode());
        assertTrue(pubEx.getReason().contains("default backend"));

        // Direct PUT updating visibility to public must also fail with 400
        CharacterUpdateDTO publicUpdate = new CharacterUpdateDTO();
        publicUpdate.setVisibility("public");
        ResponseStatusException updEx =
                assertThrows(ResponseStatusException.class, () -> api.update(20L, publicUpdate));
        assertEquals(HttpStatus.BAD_REQUEST, updEx.getStatusCode());

        // Publishing privately as draft still succeeds
        assertEquals(21L, api.publish(20L, Optional.of("private")));
    }

    @Test
    void publicApiSetsRunnableOnlyOnSearchAndCount() {
        Object previousUserService = ReflectionTestUtils.getField(AccountUtils.class, "userService");
        ReflectionTestUtils.setField(AccountUtils.class, "userService", mock(SysUserService.class));
        try {
            CharacterService service = mock(CharacterService.class);
            when(service.search(any(), any())).thenReturn(List.of());
            when(service.count(any(), any())).thenReturn(0L);

            CharacterPublicApi publicApi = new CharacterPublicApi();
            ReflectionTestUtils.setField(publicApi, "characterService", service);

            CharacterQueryDTO q = new CharacterQueryDTO();
            CharacterQueryDTO.Where where = new CharacterQueryDTO.Where();
            where.setVisibility("public");
            q.setWhere(where);

            publicApi.search(q);
            ArgumentCaptor<CharacterService.Query> searchCaptor = ArgumentCaptor.forClass(CharacterService.Query.class);
            verify(service).search(searchCaptor.capture(), any());
            assertEquals(Boolean.TRUE, searchCaptor.getValue().getWhere().getRunnableOnly());

            publicApi.count(q);
            ArgumentCaptor<CharacterService.Query> countCaptor = ArgumentCaptor.forClass(CharacterService.Query.class);
            verify(service).count(countCaptor.capture(), any());
            assertEquals(Boolean.TRUE, countCaptor.getValue().getWhere().getRunnableOnly());
        } finally {
            ReflectionTestUtils.setField(AccountUtils.class, "userService", previousUserService);
        }
    }

    @Test
    void guestAccountsBlockedFromPromptSkillAndConnectorApis() {
        authenticate("guest-1", "g1@guest", "guest");

        RoleBasedPermissionEvaluator evaluator = new RoleBasedPermissionEvaluator();
        PromptService promptService = mock(PromptService.class);
        when(promptService.getOwner(10L)).thenReturn("guest-1");
        ApplicationContext ctx = mock(ApplicationContext.class);
        when(ctx.getBean(PromptService.class)).thenReturn(promptService);
        evaluator.setApplicationContext(ctx);
        var auth = SecurityContextHolder.getContext().getAuthentication();

        assertFalse(evaluator.hasPermission(auth, "private", "promptCreateOp"));
        assertFalse(evaluator.hasPermission(auth, "10|private", "promptUpdateOp"));
        assertFalse(evaluator.hasPermission(auth, 10L, "promptDefaultOp"));
        assertFalse(evaluator.hasPermission(auth, new PromptAiParamDTO(), "aiForPromptOp"));
        assertFalse(evaluator.hasPermission(auth, "skill-1", "skillDefaultOp"));
        assertFalse(evaluator.hasPermission(auth, "conn-1", "connectorDefaultOp"));

        PromptApi promptApi = new PromptApi();
        ReflectionTestUtils.setField(promptApi, "promptService", promptService);
        assertEquals(
                HttpStatus.FORBIDDEN,
                assertThrows(ResponseStatusException.class, () -> promptApi.create(new PromptCreateDTO()))
                        .getStatusCode());
        assertEquals(
                HttpStatus.FORBIDDEN,
                assertThrows(ResponseStatusException.class, () -> promptApi.clone(10L))
                        .getStatusCode());

        SkillApi skillApi = new SkillApi(mock(SkillService.class), mock(SkillSourceFetcher.class));
        assertEquals(
                HttpStatus.FORBIDDEN,
                assertThrows(ResponseStatusException.class, skillApi::list).getStatusCode());
        assertEquals(
                HttpStatus.FORBIDDEN,
                assertThrows(ResponseStatusException.class, () -> skillApi.prepare(new SkillInstallDTO()))
                        .getStatusCode());

        ConnectorApi connectorApi = new ConnectorApi(mock(ConnectorService.class));
        assertEquals(
                HttpStatus.FORBIDDEN,
                assertThrows(ResponseStatusException.class, connectorApi::list).getStatusCode());
        assertEquals(
                HttpStatus.FORBIDDEN,
                assertThrows(ResponseStatusException.class, () -> connectorApi.create(new ConnectorWriteDTO()))
                        .getStatusCode());

        ConnectorTestApi connectorTestApi = new ConnectorTestApi(mock(ConnectorProbe.class));
        assertEquals(
                HttpStatus.FORBIDDEN,
                assertThrows(ResponseStatusException.class, () -> connectorTestApi.test("conn-1", "rev-1"))
                        .getStatusCode());
    }
}

package com.cms;

import com.cms.Configurations.ApplicationConfig;
import com.cms.Configurations.AuthController;
import com.cms.Configurations.CustomUserDetailsService;
import com.cms.Configurations.SecurityConfiguration;
import com.cms.Controller.AccountController;
import com.cms.Controller.BackupController;
import com.cms.Controller.CertificateController;
import com.cms.Controller.PublicVerifyController;
import com.cms.Controller.ReportController;
import com.cms.Controller.SpaController;
import com.cms.Controller.UserController;
import com.cms.Enum.Genders;
import com.cms.Enum.Roles;
import com.cms.Model.User;
import com.cms.Repository.OnlineVerificationRepository;
import com.cms.Repository.StudentRepository;
import com.cms.Repository.UserRepository;
import com.cms.Service.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = {UserController.class, AuthController.class, CertificateController.class, SpaController.class,
        PublicVerifyController.class, ReportController.class, BackupController.class, AccountController.class})
@Import({SecurityConfiguration.class, ApplicationConfig.class})
class SecurityConfigurationTests {

    @Autowired
    MockMvc mvc;

    @MockBean UserService userService;
    @MockBean CustomUserDetailsService customUserDetailsService;
    @MockBean ActivityLogger activityLogger;
    @MockBean CertificateService certificateService;
    @MockBean StudentService studentService;
    @MockBean CertificateVerifyService certificateVerifyService;
    @MockBean ProgrammeService programmeService;
    @MockBean DepartmentService departmentService;
    @MockBean AcademicYearService academicYearService;
    @MockBean UserActivityService userActivityService;
    @MockBean FileStorageService fileStorageService;
    @MockBean CertificateFileCleaner certificateFileCleaner;
    @MockBean LoginAttemptService loginAttemptService;
    @MockBean AccountService accountService;
    @MockBean UserRepository userRepository;
    @MockBean StudentRepository studentRepository;
    @MockBean CertificateStatusService certificateStatusService;
    @MockBean CertificateStampService certificateStampService;
    @MockBean QrCodeService qrCodeService;
    @MockBean PublicLinks publicLinks;
    @MockBean BulkCertificateUploadService bulkCertificateUploadService;
    @MockBean StudentProfileService studentProfileService;
    @MockBean PublicVerificationService publicVerificationService;
    @MockBean RateLimiter rateLimiter;
    @MockBean ReportService reportService;
    @MockBean OnlineVerificationRepository onlineVerificationRepository;
    @MockBean BackupService backupService;
    @MockBean TotpService totpService;
    @MockBean MailService mailService;

    private static final String REGISTER_PARAMS =
            "userId=99&fullName=Eve&username=eve&gender=MALE&role=ROLE_ADMIN&password=pw";

    @Test
    void anonymousUserCannotRegisterAnAccount() throws Exception {
        mvc.perform(post("/register/user?" + REGISTER_PARAMS).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
    }

    @Test
    @WithMockUser(roles = "CLIENT")
    void clientCannotRegisterAnAccount() throws Exception {
        mvc.perform(post("/register/user?" + REGISTER_PARAMS).with(csrf()))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "CLIENT")
    void clientCannotDeleteUsers() throws Exception {
        mvc.perform(delete("/certificate-management-system/user/delete/1").with(csrf()))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "CLIENT")
    void clientCannotDeleteCertificates() throws Exception {
        mvc.perform(delete("/certificate/delete/1").with(csrf()))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCanDeleteUsersWithCsrfToken() throws Exception {
        when(userService.userExistByUserId(anyInt())).thenReturn(true);
        mvc.perform(delete("/certificate-management-system/user/delete/1").with(csrf()))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void requestsWithoutCsrfTokenAreRejected() throws Exception {
        when(userService.userExistByUserId(anyInt())).thenReturn(true);
        mvc.perform(delete("/certificate-management-system/user/delete/1"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void userListDoesNotExposePasswordHashes() throws Exception {
        User user = new User();
        user.setUserId(1);
        user.setFullName("Admin");
        user.setUsername("admin");
        user.setGender(Genders.values()[0]);
        user.setRole(Roles.ROLE_ADMIN);
        user.setPassword("$2a$10$secret-hash");
        when(userService.usersList()).thenReturn(List.of(user));

        mvc.perform(get("/certificate-management-system/user/all"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("\"fullName\":\"Admin\"")))
                .andExpect(content().string(not(containsString("password"))))
                .andExpect(content().string(not(containsString("secret-hash"))));
    }

    @Test
    void anonymousUserCannotViewCertificateFiles() throws Exception {
        mvc.perform(get("/certificate/file/1"))
                .andExpect(status().is3xxRedirection());
    }

    @Test
    @WithMockUser(roles = "CLIENT")
    void unknownEndpointsAreDenied() throws Exception {
        mvc.perform(get("/proxy/certificates?pdfPath=@example.com/"))
                .andExpect(status().isForbidden());
    }

    // ---------- React app ----------

    private static final String XHR = "X-Requested-With";

    @Test
    void appShellIsPublicForTheLoginPage() throws Exception {
        mvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(forwardedUrl("/static/app/index.html"));
    }

    @Test
    void anonymousPageRequestGetsTheAppShell() throws Exception {
        // The app itself sends the visitor to the sign-in page, and back to this page afterwards
        mvc.perform(get("/admin/dashboard"))
                .andExpect(status().isOk())
                .andExpect(forwardedUrl("/static/app/index.html"));
    }

    @Test
    void onlyPageLoadsArePublicUnderAppUrls() throws Exception {
        mvc.perform(post("/admin/dashboard").with(csrf()))
                .andExpect(status().is3xxRedirection());
    }

    @Test
    void anonymousApiRequestFromTheAppGets401() throws Exception {
        mvc.perform(get("/certificate/all").header(XHR, "XMLHttpRequest"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void failedLoginFromTheAppGets401Json() throws Exception {
        mvc.perform(post("/perform_login").with(csrf()).header(XHR, "XMLHttpRequest")
                        .param("userId", "1").param("password", "wrong"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid user ID or password."));
    }

    @Test
    @WithMockUser(roles = "CLIENT")
    void clientGetsTheAppShellForAdminPagesButNotTheirData() throws Exception {
        // The app redirects a client to their own dashboard; the data behind the page stays admin-only
        mvc.perform(get("/admin/setup/users"))
                .andExpect(status().isOk())
                .andExpect(forwardedUrl("/static/app/index.html"));
        mvc.perform(get("/certificate-management-system/user/all").header(XHR, "XMLHttpRequest"))
                .andExpect(status().isForbidden());
    }

    // ---------- Public verification, reports, backups and accounts ----------

    @Test
    void anyoneCanCheckACertificateCode() throws Exception {
        when(rateLimiter.tryAcquire(anyString(), anyInt(), any())).thenReturn(true);
        when(publicVerificationService.verify(anyString(), any(), any(), any()))
                .thenReturn(Optional.of(Map.of("studentName", "Ama Mensah")));
        mvc.perform(get("/public/verify/7KQ2-M9XD").header(XHR, "XMLHttpRequest"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.found").value(true))
                .andExpect(jsonPath("$.certificate.studentName").value("Ama Mensah"));
        mvc.perform(get("/verify/7KQ2-M9XD"))
                .andExpect(status().isOk())
                .andExpect(forwardedUrl("/static/app/index.html"));
    }

    @Test
    void codeChecksAreRateLimited() throws Exception {
        when(rateLimiter.tryAcquire(anyString(), anyInt(), any())).thenReturn(false);
        mvc.perform(get("/public/verify/7KQ2-M9XD").header(XHR, "XMLHttpRequest"))
                .andExpect(status().isTooManyRequests());
    }

    @Test
    @WithMockUser(roles = "CLIENT")
    void clientsCannotSeeReportsOrBackups() throws Exception {
        mvc.perform(get("/reports/summary").header(XHR, "XMLHttpRequest")).andExpect(status().isForbidden());
        mvc.perform(get("/reports/export").header(XHR, "XMLHttpRequest")).andExpect(status().isForbidden());
        mvc.perform(get("/backups").header(XHR, "XMLHttpRequest")).andExpect(status().isForbidden());
        mvc.perform(post("/backups/run").with(csrf()).header(XHR, "XMLHttpRequest")).andExpect(status().isForbidden());
    }

    @Test
    void anonymousUsersCannotDownloadBackups() throws Exception {
        mvc.perform(get("/backups/download/cms-backup-20260101-020000.zip").header(XHR, "XMLHttpRequest"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "CLIENT")
    void clientsCannotUseUserAdministration() throws Exception {
        mvc.perform(post("/certificate-management-system/user/reset-password/1").with(csrf())
                        .param("temporaryPassword", "Temp12345"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/certificate-management-system/user/unlock/1").with(csrf())).andExpect(status().isForbidden());
    }

    @Test
    void forgottenPasswordFormIsPublicButOtherAccountActionsAreNot() throws Exception {
        when(rateLimiter.tryAcquire(anyString(), anyInt(), any())).thenReturn(true);
        mvc.perform(post("/account/forgot-password").with(csrf()).header(XHR, "XMLHttpRequest").param("userIdOrEmail", "1"))
                .andExpect(status().isOk());
        mvc.perform(post("/account/change-password").with(csrf()).header(XHR, "XMLHttpRequest")
                        .param("currentPassword", "a").param("newPassword", "b"))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/account/2fa/setup").with(csrf()).header(XHR, "XMLHttpRequest"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "5", roles = "CLIENT")
    void temporaryPasswordBlocksEverythingButTheAccountPages() throws Exception {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(SecurityConfiguration.MUST_CHANGE_PASSWORD, true);
        mvc.perform(get("/certificate/all").session(session).header(XHR, "XMLHttpRequest"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.mustChangePassword").value(true));
        mvc.perform(get("/client/dashboard").session(session))
                .andExpect(status().isOk());

        User user = new User();
        user.setUserId(5);
        user.setRole(Roles.ROLE_CLIENT);
        when(userService.findById(5)).thenReturn(user);
        mvc.perform(get("/account/me").session(session).header(XHR, "XMLHttpRequest"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(username = "5", roles = "CLIENT")
    void twoFactorIsOnlyForAdministrators() throws Exception {
        User user = new User();
        user.setUserId(5);
        user.setRole(Roles.ROLE_CLIENT);
        when(userService.findById(5)).thenReturn(user);
        mvc.perform(post("/account/2fa/setup").with(csrf()).header(XHR, "XMLHttpRequest"))
                .andExpect(status().isForbidden());
    }

    @Test
    void lockedAccountsGetAClearMessage() throws Exception {
        when(loginAttemptService.recordFailure("1")).thenReturn(true);
        when(loginAttemptService.getLockDuration()).thenReturn(java.time.Duration.ofMinutes(15));
        mvc.perform(post("/perform_login").with(csrf()).header(XHR, "XMLHttpRequest")
                        .param("userId", "1").param("password", "wrong"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value(containsString("locked")));
    }
}

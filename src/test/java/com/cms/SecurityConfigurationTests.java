package com.cms;

import com.cms.Configurations.ApplicationConfig;
import com.cms.Configurations.AuthController;
import com.cms.Configurations.CustomUserDetailsService;
import com.cms.Configurations.SecurityConfiguration;
import com.cms.Controller.CertificateController;
import com.cms.Controller.UserController;
import com.cms.Enum.Genders;
import com.cms.Enum.Roles;
import com.cms.Model.User;
import com.cms.Service.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = {UserController.class, AuthController.class, CertificateController.class})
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
}

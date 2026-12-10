package vn.iotstar;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import vn.iotstar.dto.UserDTO;
import vn.iotstar.entity.Role;
import vn.iotstar.entity.User;
import vn.iotstar.mapper.UserMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class LoginSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserMapper userMapper;

    @Test
    void loginPageIsAccessible() throws Exception {
        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("IOTSTAR SHOP")))
                .andExpect(content().string(containsString("name=\"email\"")));
    }

    @Test
    void adminCanLoginWithSeededEmailAndPassword() throws Exception {
        mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("email", "trungnh@hcmute.edu.vn")
                        .param("password", "123456"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/dashboard"));
    }

    @Test
    void invalidCredentialsRedirectToLoginError() throws Exception {
        mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("email", "trungnh@hcmute.edu.vn")
                        .param("password", "wrongpass"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?error=true"));
    }

    @Test
    @WithMockUser(username = "trungnh@hcmute.edu.vn", roles = {"ADMIN"})
    void adminCanAccessDashboardAndSeeEmailInHeader() throws Exception {
        mockMvc.perform(get("/dashboard"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("trungnh@hcmute.edu.vn")));
    }

    @Test
    @WithMockUser(username = "user@hcmute.edu.vn", roles = {"USER"})
    void normalUserIsForbiddenFromDashboardButSeesEmailOnHome() throws Exception {
        mockMvc.perform(get("/dashboard"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("user@hcmute.edu.vn")));
    }

    @Test
    void userMapperMapsEntityToDto() {
        Role role = new Role("ADMIN");
        role.setId(1L);

        User user = new User();
        user.setId(10L);
        user.setEmail("test@hcmute.edu.vn");
        user.setFullName("Test User");
        user.setEnabled(true);
        user.setRole(role);

        UserDTO dto = userMapper.toDto(user);
        assertThat(dto.getId()).isEqualTo(10L);
        assertThat(dto.getEmail()).isEqualTo("test@hcmute.edu.vn");
        assertThat(dto.getRoleId()).isEqualTo(1L);
        assertThat(dto.getRoleName()).isEqualTo("ADMIN");
    }
}

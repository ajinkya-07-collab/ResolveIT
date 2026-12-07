package com.resolveit;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.resolveit.dto.Requests;
import com.resolveit.enums.Role;
import com.resolveit.service.AccountService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.*;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.http.MediaType;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class WorkflowIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired AccountService accounts;
    private static final String PASSWORD = "LocalTestPassword123";
    private long engineer;

    @DynamicPropertySource
    static void testDatabase(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> System.getenv().getOrDefault("TEST_DB_URL",
            "jdbc:h2:mem:resolveit;MODE=PostgreSQL;DB_CLOSE_DELAY=-1"));
        registry.add("spring.datasource.username", () -> System.getenv().getOrDefault("TEST_DB_USERNAME","sa"));
        registry.add("spring.datasource.password", () -> System.getenv().getOrDefault("TEST_DB_PASSWORD",""));
    }

    @BeforeEach
    void provision() {
        accounts.create(account("admin@test.example"),Role.ADMIN);
        engineer = accounts.create(account("engineer@test.example"),Role.ENGINEER).id();
        accounts.create(account("other@test.example"),Role.EMPLOYEE);
        accounts.create(account("other-engineer@test.example"),Role.ENGINEER);
    }

    @Test
    void authenticatesAndEnforcesTicketWorkflow() throws Exception {
        mvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/register")).andExpect(status().isForbidden());
        String registration = json.writeValueAsString(account("owner@test.example"));
        call(post("/api/auth/register"),null,registration).andExpect(status().isCreated()).andExpect(jsonPath("$.role").value("EMPLOYEE"));
        call(post("/api/auth/register"),null,registration).andExpect(status().isConflict());
        var owner = login("owner@test.example");
        var admin = login("admin@test.example");
        var support = login("engineer@test.example");
        var otherEmployee = login("other@test.example");
        var otherEngineer = login("other-engineer@test.example");

        mvc.perform(get("/api/admin/users").session(owner)).andExpect(status().isForbidden());
        var result = call(post("/api/tickets"),owner,
            "{\"title\":\"Cannot print\",\"description\":\"Queue stalled\",\"categoryId\":6,\"priority\":\"HIGH\"}")
            .andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("OPEN")).andReturn();
        long id = json.readTree(result.getResponse().getContentAsString()).get("id").asLong();
        String url = "/api/tickets/" + id;
        String assign = "/api/admin/tickets/" + id + "/assign";
        mvc.perform(get(url).session(otherEmployee)).andExpect(status().isForbidden());
        mvc.perform(get(url).session(support)).andExpect(status().isForbidden());
        call(patch(assign),admin,"{\"engineerId\":1}").andExpect(status().isBadRequest());
        call(patch(assign),admin,"{\"engineerId\":" + engineer + "}").andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("ASSIGNED"));
        mvc.perform(get(url).session(otherEngineer)).andExpect(status().isForbidden());
        call(patch(url + "/status"),support,"{\"status\":\"RESOLVED\"}").andExpect(status().isBadRequest());
        call(patch(url + "/status"),support,"{\"status\":\"IN_PROGRESS\"}").andExpect(status().isOk());
        call(patch(url + "/status"),support,"{\"status\":\"RESOLVED\"}").andExpect(status().isBadRequest());
        call(post(url + "/comments"),support,"{\"text\":\"Investigating printer queue\"}").andExpect(status().isCreated());
        String resolution = "{\"status\":\"RESOLVED\",\"notes\":\"Queue cleared\"}";
        call(patch(url + "/status"),support,resolution).andExpect(status().isOk());
        call(patch(url + "/reopen"),owner,"{\"text\":\"Issue returned\"}").andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("REOPENED"));
        call(patch(url + "/status"),support,"{\"status\":\"IN_PROGRESS\"}").andExpect(status().isOk());
        call(patch(url + "/status"),support,resolution).andExpect(status().isOk());
        call(patch(url + "/close"),owner,null).andExpect(status().isOk());
        call(post(url + "/feedback"),owner,"{\"rating\":6}").andExpect(status().isBadRequest());
        call(post(url + "/feedback"),owner,"{\"rating\":5}").andExpect(status().isCreated());
        call(post(url + "/feedback"),owner,"{\"rating\":5}").andExpect(status().isConflict());
        mvc.perform(get(url + "/activity").session(owner)).andExpect(status().isOk()).andExpect(jsonPath("$[0].action").value("CREATED"));
        mvc.perform(get("/api/notifications").session(support)).andExpect(status().isOk()).andExpect(jsonPath("$[0].read").value(false));
        call(patch("/api/notifications/read-all"),support,null).andExpect(status().isNoContent());
        mvc.perform(get("/api/notifications").session(support)).andExpect(jsonPath("$[0].read").value(true));
        mvc.perform(get("/api/dashboard/admin").session(admin)).andExpect(status().isOk()).andExpect(jsonPath("$.metrics['Total tickets']").value(1));
        mvc.perform(get("/api/admin/reports/export").session(admin)).andExpect(status().isOk());
        call(post("/api/auth/logout"),owner,null).andExpect(status().isNoContent());
    }

    private static Requests.Account account(String email) {
        return new Requests.Account(email,email,PASSWORD,"Test",null);
    }

    private MockHttpSession login(String email) throws Exception {
        return (MockHttpSession) mvc.perform(post("/api/auth/login").with(csrf())
            .param("email",email).param("password",PASSWORD)).andExpect(status().isNoContent())
            .andReturn().getRequest().getSession(false);
    }

    private ResultActions call(MockHttpServletRequestBuilder request, MockHttpSession session, String body) throws Exception {
        if (session != null) request.session(session);
        if (body != null) request.contentType(MediaType.APPLICATION_JSON).content(body);
        return mvc.perform(request.with(csrf()));
    }
}

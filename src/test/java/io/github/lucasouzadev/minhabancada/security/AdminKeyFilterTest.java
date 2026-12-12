package io.github.lucasouzadev.minhabancada.security;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class AdminKeyFilterTest {

    @Test
    void semChaveConfiguradaAGravacaoFicaDesligada() throws Exception {
        var response = run(new AdminKeyFilter(""), "POST", "/api/collection", "qualquer");

        assertThat(response.status()).isEqualTo(503);
        assertThat(response.passed()).isFalse();
        assertThat(response.body()).contains("Gravação desligada");
    }

    @Test
    void semChaveConfiguradaALeituraContinua() throws Exception {
        assertThat(run(new AdminKeyFilter(""), "GET", "/api/collection", null).passed()).isTrue();
    }

    @Test
    void comparaAChaveIgnorandoEspacosNasPontas() throws Exception {
        var filter = new AdminKeyFilter(" segredo\n");

        assertThat(run(filter, "PATCH", "/api/collection/1", "segredo").passed()).isTrue();
        assertThat(run(filter, "PUT", "/api/collection/1", "Segredo").status()).isEqualTo(401);
        assertThat(run(filter, "DELETE", "/api/collection/1", null).status()).isEqualTo(401);
    }

    @Test
    void leituraComChaveInvalidaNaoPassaComoPublica() throws Exception {
        assertThat(run(new AdminKeyFilter("segredo"), "GET", "/api/collection", "errada").status()).isEqualTo(401);
        assertThat(run(new AdminKeyFilter("segredo"), "HEAD", "/api/collection", "errada").status()).isEqualTo(401);
    }

    @Test
    void chaveValidaMarcaLeituraAdministrativaESemChaveNaoMarca() throws Exception {
        var filter = new AdminKeyFilter("segredo");
        var request = new MockHttpServletRequest("GET", "/api/collection");
        request.addHeader(AdminKeyFilter.HEADER, "segredo");
        var response = new MockHttpServletResponse();
        filter.doFilter(request, response, new MockFilterChain());
        assertThat(AdminKeyFilter.isAdmin(request)).isTrue();
        assertThat(response.getHeader("Cache-Control")).isEqualTo("no-store");
        assertThat(response.getHeaders("Vary")).contains(AdminKeyFilter.HEADER);

        var publicRequest = new MockHttpServletRequest("GET", "/api/collection");
        filter.doFilter(publicRequest, new MockHttpServletResponse(), new MockFilterChain());
        assertThat(AdminKeyFilter.isAdmin(publicRequest)).isFalse();
    }

    @Test
    void foraDaApiNaoPedeChave() throws Exception {
        assertThat(run(new AdminKeyFilter("segredo"), "POST", "/actuator/health", null).passed()).isTrue();
    }

    private static Result run(AdminKeyFilter filter, String method, String uri, String key) throws Exception {
        var request = new MockHttpServletRequest(method, uri);
        if (key != null) {
            request.addHeader(AdminKeyFilter.HEADER, key);
        }
        var response = new MockHttpServletResponse();
        var chain = new MockFilterChain();
        filter.doFilter(request, response, chain);
        return new Result(response.getStatus(), chain.getRequest() != null, response.getContentAsString());
    }

    private record Result(int status, boolean passed, String body) {}
}

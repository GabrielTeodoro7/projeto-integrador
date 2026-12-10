package br.com.launchcontrol;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

class RecuperacaoSenhaServiceTest {

    private static <T> T stub(Class<T> type, InvocationHandler behavior) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, behavior));
    }

    @Test
    void appliesBudgetBeforeAccountLookupAndKeepsRecoveryReplyGeneric() {
        var lookups = new AtomicInteger();
        var users = stub(UsuarioRepo.class, (proxy, method, args) -> {
            assertEquals("findByEmail", method.getName());
            assertEquals("visitante@example.com", args[0]);
            lookups.incrementAndGet();
            return Optional.empty();
        });
        var tokens = stub(TokenRecuperacaoSenhaRepo.class, (proxy, method, args) -> {
            throw new AssertionError("Unexpected token operation");
        });
        var encoder = stub(PasswordEncoder.class, (proxy, method, args) -> {
            throw new AssertionError("Unexpected password operation");
        });
        var service = new RecuperacaoSenhaService(users, tokens, encoder);

        assertDoesNotThrow(() -> service.solicitar("Visitante@EXAMPLE.com"));
        assertDoesNotThrow(() -> service.solicitar("visitante@example.com "));
        assertDoesNotThrow(() -> service.solicitar(" visitante@example.com"));
        assertDoesNotThrow(() -> service.solicitar("visitante@example.com"));
        assertEquals(3, lookups.get());
    }
}

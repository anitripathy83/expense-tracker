package com.expensetracker.ui.utils;

import com.expensetracker.ui.models.Expense;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

/** Runs the client against a stub server that returns a canned response. */
class ApiClientTest {

    private static HttpServer server;
    private static volatile int status;
    private static volatile String response;
    private static volatile String received;

    @BeforeAll
    static void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/", exchange -> {
            received = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            byte[] body = response.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status, body.length == 0 ? -1 : body.length);
            if (body.length > 0) exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();
        // Must be set before ApiClient is first used
        System.setProperty("expensetracker.api.url",
                "http://localhost:" + server.getAddress().getPort() + "/api/expenses");
    }

    @AfterAll
    static void stopServer() {
        server.stop(0);
        System.clearProperty("expensetracker.api.url");
    }

    private static void respond(int newStatus, String newResponse) {
        status = newStatus;
        response = newResponse;
    }

    private static final Expense LUNCH = new Expense("Lunch", new BigDecimal("12.50"), "Food", "2026-12-01", "");

    @Test
    void returnsTheCreatedExpense() throws IOException {
        respond(201, "{\"id\":7,\"title\":\"Lunch\",\"amount\":12.50}");
        Expense created = ApiClient.createExpense(LUNCH);
        assertEquals(7L, created.getId());
        assertEquals(new BigDecimal("12.50"), created.getAmount());
        assertTrue(received.contains("\"amount\":12.50"), received);
    }

    @Test
    void reportsWhyTheServerRejectedAnExpense() {
        respond(400, "{\"status\":400,\"detail\":\"Title is required\"}");
        ApiException e = assertThrows(ApiException.class, () -> ApiClient.createExpense(LUNCH));
        assertEquals("Title is required", e.getMessage());
        assertFalse(e.isNotFound());
    }

    @Test
    void failedUpdateAndDeleteAreReported() {
        respond(404, "{\"detail\":\"Expense not found with id: 9\"}");
        assertTrue(assertThrows(ApiException.class, () -> ApiClient.updateExpense(9L, LUNCH)).isNotFound());
        assertTrue(assertThrows(ApiException.class, () -> ApiClient.deleteExpense(9L)).isNotFound());
    }

    @Test
    void successfulDeleteWithEmptyBodyIsFine() {
        respond(204, "");
        assertDoesNotThrow(() -> ApiClient.deleteExpense(1L));
    }

    @Test
    void nonJsonErrorsGetAGenericMessage() {
        for (String body : new String[]{"", "<html>oops</html>", "[]", "{\"detail\":null}"}) {
            respond(500, body);
            ApiException e = assertThrows(ApiException.class, ApiClient::getAllExpenses, body);
            assertTrue(e.getMessage().contains("HTTP 500"), body);
        }
    }
}

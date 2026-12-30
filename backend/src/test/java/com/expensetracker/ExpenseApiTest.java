package com.expensetracker;

import com.expensetracker.model.Expense;
import com.expensetracker.repository.ExpenseRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Exercises the API end to end against an in-memory database. */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:test")
@AutoConfigureMockMvc
class ExpenseApiTest {

    private static final String API = "/api/expenses";

    @Autowired MockMvc mvc;
    @Autowired ExpenseRepository repository;

    @BeforeEach
    void clear() {
        repository.deleteAll();
    }

    private Expense saved(String title, String amount, String category, String date) {
        return repository.save(new Expense(null, title, new BigDecimal(amount), category, LocalDate.parse(date), null));
    }

    private static String json(String title, String amount, String category, String date) {
        return """
                {"title":"%s","amount":%s,"category":"%s","date":"%s"}""".formatted(title, amount, category, date);
    }

    private ResultActions create(String body) throws Exception {
        return mvc.perform(post(API).contentType(APPLICATION_JSON).content(body));
    }

    @Test
    void createsAndReadsBackAnExpense() throws Exception {
        create(json("  Lunch ", "12.5", "Food", "2026-12-01")).andExpect(status().isCreated());

        mvc.perform(get(API)).andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].title").value("Lunch"))
                .andExpect(jsonPath("$[0].amount").value(12.5))
                .andExpect(jsonPath("$[0].date").value("2026-12-01"));
    }

    @Test
    void createIgnoresClientSuppliedIdInsteadOfOverwriting() throws Exception {
        Expense original = saved("Original", "10.00", "Food", "2026-12-01");

        create("""
                {"id":%d,"title":"New","amount":5,"category":"Food","date":"2026-12-02"}"""
                .formatted(original.getId())).andExpect(status().isCreated());

        assertThat(repository.count()).isEqualTo(2);
        assertThat(repository.findById(original.getId()).orElseThrow().getTitle()).isEqualTo("Original");
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "{\"title\":\" \",\"amount\":5,\"category\":\"Food\",\"date\":\"2026-12-01\"}      | Title is required",
            "{\"title\":\"a\",\"category\":\"Food\",\"date\":\"2026-12-01\"}                   | Amount is required",
            "{\"title\":\"a\",\"amount\":-50,\"category\":\"Food\",\"date\":\"2026-12-01\"}    | Amount must be greater than zero",
            "{\"title\":\"a\",\"amount\":1.005,\"category\":\"Food\",\"date\":\"2026-12-01\"}  | 2 decimal places",
            "{\"title\":\"a\",\"amount\":5,\"date\":\"2026-12-01\"}                            | Category is required",
            "{\"title\":\"a\",\"amount\":5,\"category\":\"Food\"}                              | Date is required",
    })
    void rejectsInvalidExpensesOnCreateAndUpdate(String body, String message) throws Exception {
        create(body).andExpect(status().isBadRequest()).andExpect(jsonPath("$.detail", containsString(message)));

        Expense existing = saved("Keep me", "1.00", "Food", "2026-12-01");
        mvc.perform(put(API + "/" + existing.getId()).contentType(APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.detail", containsString(message)));

        assertThat(repository.findAll()).extracting(Expense::getTitle).containsExactly("Keep me");
    }

    @Test
    void descriptionMayBeUpTo255Characters() throws Exception {
        String template = """
                {"title":"a","amount":5,"category":"Food","date":"2026-12-01","description":"%s"}""";
        create(template.formatted("d".repeat(255))).andExpect(status().isCreated());
        create(template.formatted("d".repeat(256))).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail", containsString("at most 255")));
    }

    @Test
    void malformedDateIsABadRequest() throws Exception {
        create(json("a", "5", "Food", "garbage")).andExpect(status().isBadRequest());
    }

    @Test
    void updatesAnExpense() throws Exception {
        Expense e = saved("Old", "1.00", "Food", "2026-12-01");
        mvc.perform(put(API + "/" + e.getId()).contentType(APPLICATION_JSON)
                        .content(json("New", "2.50", "Travel", "2026-12-05")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(e.getId()))
                .andExpect(jsonPath("$.title").value("New"))
                .andExpect(jsonPath("$.category").value("Travel"));
        assertThat(repository.count()).isEqualTo(1);
    }

    @Test
    void deletesAnExpense() throws Exception {
        Expense e = saved("Bye", "1.00", "Food", "2026-12-01");
        mvc.perform(delete(API + "/" + e.getId())).andExpect(status().isNoContent());
        assertThat(repository.count()).isZero();
    }

    @Test
    void missingExpenseIsNotFound() throws Exception {
        mvc.perform(get(API + "/999999")).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail", containsString("999999")));
        mvc.perform(delete(API + "/999999")).andExpect(status().isNotFound());
        mvc.perform(put(API + "/999999").contentType(APPLICATION_JSON)
                .content(json("a", "5", "Food", "2026-12-01"))).andExpect(status().isNotFound());
    }

    @Test
    void filtersByCategoryAndInclusiveDateRange() throws Exception {
        saved("A", "1.00", "Food", "2026-11-01");
        saved("B", "1.00", "Transport", "2026-11-30");
        saved("C", "1.00", "Food", "2026-12-01");

        mvc.perform(get(API + "/category/Food")).andExpect(jsonPath("$[*].title", contains("A", "C")));
        mvc.perform(get(API + "/range?start=2026-11-01&end=2026-11-30"))
                .andExpect(jsonPath("$[*].title", contains("A", "B")));
        mvc.perform(get(API + "/range?start=2026-12-01&end=2026-11-01")).andExpect(status().isBadRequest());
    }

    @Test
    void totalsAreExactAndLargestCategoryComesFirst() throws Exception {
        mvc.perform(get(API + "/summary/total")).andExpect(jsonPath("$.total").value(0));
        for (int i = 0; i < 10; i++) saved("cent", "0.10", "Food", "2026-12-01");
        saved("Rent", "1200.00", "Housing", "2026-12-01");

        // Ten times 0.10 as double is 0.9999999999999999
        mvc.perform(get(API + "/summary/total")).andExpect(content().string("{\"total\":1201.00}"));
        mvc.perform(get(API + "/summary/by-category"))
                .andExpect(content().string("{\"Housing\":1200.00,\"Food\":1.00}"));
    }

    @Test
    void otherWebsitesGetNoCorsPermission() throws Exception {
        mvc.perform(get(API).header("Origin", "https://evil.example"))
                .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
    }

    @Test
    void servesTheWebPage() throws Exception {
        mvc.perform(get("/")).andExpect(status().isOk()).andExpect(forwardedUrl("index.html"));
        for (String file : List.of("index.html", "style.css", "favicon.svg", "app.js", "api.js", "chart.js", "expenses.js", "format.js")) {
            mvc.perform(get("/" + file)).andExpect(status().isOk())
                    .andExpect(header().string("Cache-Control", "no-cache"));
        }
    }
}

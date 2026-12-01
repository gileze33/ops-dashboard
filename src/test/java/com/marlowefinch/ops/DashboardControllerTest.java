package com.marlowefinch.ops;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/** The JSON API through MockMvc, plus one real HTTP call to observe the error path. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@ActiveProfiles("demo")
class DashboardControllerTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private TestRestTemplate http;

    @Test
    void healthReportsUpAndTheFixedToday() throws Exception {
        mvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.today").value("2026-09-21"));
    }

    @Test
    void kpisDefaultToTheLast30DaysEndingToday() throws Exception {
        mvc.perform(get("/api/kpis"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.from").value("2026-08-22"))
                .andExpect(jsonPath("$.to").value("2026-09-21"))
                .andExpect(jsonPath("$.onTimeRate").value(0.937))
                .andExpect(jsonPath("$.openTickets").value(114))
                .andExpect(jsonPath("$.revenue").value(360095.5))
                .andExpect(jsonPath("$.orders").value(624));
    }

    @Test
    void kpisAcceptAnExplicitRange() throws Exception {
        mvc.perform(get("/api/kpis").param("from", "2026-07-01").param("to", "2026-07-31"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.from").value("2026-07-01"))
                .andExpect(jsonPath("$.to").value("2026-07-31"))
                .andExpect(jsonPath("$.orders").value(679))
                .andExpect(jsonPath("$.revenue").value(480209.5));
    }

    @Test
    void onTimeReturnsOneRowPerCarrier() throws Exception {
        mvc.perform(get("/api/deliveries/on-time"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(4)))
                .andExpect(jsonPath("$[1].carrier").value("Kessler Logistics"))
                .andExpect(jsonPath("$[1].delivered").value(265))
                .andExpect(jsonPath("$[1].onTime").value(238))
                .andExpect(jsonPath("$[1].rate").value(0.8981));
    }

    @Test
    void lateReturnsOrderCarrierDatesAndDaysLateAndRespectsTheLimit() throws Exception {
        mvc.perform(get("/api/deliveries/late").param("from", "2026-09-14").param("to", "2026-09-21").param("limit", "3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].orderRef").isString())
                .andExpect(jsonPath("$[0].carrier").isString())
                .andExpect(jsonPath("$[0].promisedDate").isString())
                .andExpect(jsonPath("$[0].deliveredDate").isString())
                .andExpect(jsonPath("$[0].daysLate").isNumber());
    }

    @Test
    void lateWithFromAfterToIsRejectedWithAnOrderError() throws Exception {
        mvc.perform(get("/api/deliveries/late").param("from", "2026-09-21").param("to", "2026-09-01"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors", hasSize(1)))
                .andExpect(jsonPath("$.errors[0]").value(ORDER));
    }

    @Test
    void ticketsByCategoryReturnsOpenAndTotalPerCategory() throws Exception {
        mvc.perform(get("/api/tickets/by-category"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(5)))
                .andExpect(jsonPath("$[0].category").value("Delivery delay"))
                .andExpect(jsonPath("$[0].open").value(41))
                .andExpect(jsonPath("$[0].total").value(90));
    }

    @Test
    void vendorsIncludeDaysUntilContractEndAndTheNoticeWindowFlag() throws Exception {
        mvc.perform(get("/api/vendors"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(8)))
                .andExpect(jsonPath("$[0].name").value("Volta Parts GmbH"))
                .andExpect(jsonPath("$[0].contractEnd").value("2026-10-15"))
                .andExpect(jsonPath("$[0].noticeDays").value(30))
                .andExpect(jsonPath("$[0].daysUntilContractEnd").value(24))
                .andExpect(jsonPath("$[0].inNoticeWindow").value(true))
                .andExpect(jsonPath("$[7].inNoticeWindow").value(false));
    }

    private static final String FROM_ISO = "from must be an ISO date (YYYY-MM-DD)";
    private static final String TO_ISO = "to must be an ISO date (YYYY-MM-DD)";
    private static final String ORDER = "from must be on or before to";
    private static final String SPAN = "the range from..to may span at most 366 days";
    private static final String LIMIT = "limit must be an integer between 1 and 500";
    private static final String[] DATE_ENDPOINTS = {
        "/api/kpis", "/api/deliveries/on-time", "/api/deliveries/late", "/api/tickets/by-category"
    };

    /** A real HTTP call is used here to see the response a client gets, not just MockMvc's view. */
    @Test
    void malformedFromIsRejectedWith400AndTheFromError() {
        ResponseEntity<String> response = http.getForEntity("/api/kpis?from=next-tuesday", String.class);
        assertThat(response.getStatusCode().value()).isEqualTo(400);
        assertThat(response.getBody()).isEqualTo("{\"errors\":[\"" + FROM_ISO + "\"]}");
    }

    @Test
    void malformedToIsRejectedWithTheToError() throws Exception {
        mvc.perform(get("/api/kpis").param("to", "2026-13-45"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors", hasSize(1)))
                .andExpect(jsonPath("$.errors[0]").value(TO_ISO));
    }

    @Test
    void wellFormedButImpossibleDateIsRejected() throws Exception {
        mvc.perform(get("/api/kpis").param("from", "2026-02-30"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0]").value(FROM_ISO));
    }

    @Test
    void fromAfterToIsRejectedOnKpis() throws Exception {
        mvc.perform(get("/api/kpis").param("from", "2026-09-21").param("to", "2026-09-01"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors", hasSize(1)))
                .andExpect(jsonPath("$.errors[0]").value(ORDER));
    }

    @Test
    void fromEqualToToIsAccepted() throws Exception {
        mvc.perform(get("/api/kpis").param("from", "2026-09-21").param("to", "2026-09-21"))
                .andExpect(status().isOk());
    }

    @Test
    void a367DayRangeIsRejected() throws Exception {
        mvc.perform(get("/api/kpis").param("from", "2025-09-20").param("to", "2026-09-21"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors", hasSize(1)))
                .andExpect(jsonPath("$.errors[0]").value(SPAN));
    }

    @Test
    void a366DayRangeBothEndsIncludedIsAccepted() throws Exception {
        mvc.perform(get("/api/kpis").param("from", "2025-09-21").param("to", "2026-09-21"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.from").value("2025-09-21"))
                .andExpect(jsonPath("$.to").value("2026-09-21"));
    }

    @Test
    void aSingleFromFarInThePastExceedsTheSpanBecauseToDefaultsToToday() throws Exception {
        mvc.perform(get("/api/kpis").param("from", "2020-01-01"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0]").value(SPAN));
    }

    @Test
    void limitZeroIsRejected() throws Exception {
        mvc.perform(get("/api/deliveries/late").param("limit", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors", hasSize(1)))
                .andExpect(jsonPath("$.errors[0]").value(LIMIT));
    }

    @Test
    void limit501IsRejected() throws Exception {
        mvc.perform(get("/api/deliveries/late").param("limit", "501"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0]").value(LIMIT));
    }

    @Test
    void negativeNonNumericAndOverflowingLimitsAreRejected() throws Exception {
        for (String bad : new String[] {"-1", "abc", "1.5", "99999999999999999999", "+5", "0005", "\u0665", "0x10", "1e2"}) {
            mvc.perform(get("/api/deliveries/late").param("limit", bad))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors", hasSize(1)))
                    .andExpect(jsonPath("$.errors[0]").value(LIMIT));
        }
    }

    /** Security review: a non-JSON Accept header used to turn the 400 into a 500. */
    @Test
    void invalidInputIsA400EvenWhenTheClientDoesNotAcceptJson() {
        HttpHeaders headers = new HttpHeaders();
        headers.set(HttpHeaders.ACCEPT, "text/html");
        ResponseEntity<String> response = http.exchange(
                "/api/kpis?from=next-tuesday", HttpMethod.GET, new HttpEntity<>(headers), String.class);
        assertThat(response.getStatusCode().value()).isEqualTo(400);
        assertThat(response.getBody()).isEqualTo("{\"errors\":[\"" + FROM_ISO + "\"]}");
    }

    @Test
    void limitBoundariesOneAndFiveHundredAreAccepted() throws Exception {
        mvc.perform(get("/api/deliveries/late").param("from", "2026-07-01").param("to", "2026-09-21").param("limit", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));
        mvc.perform(get("/api/deliveries/late").param("from", "2026-07-01").param("to", "2026-09-21").param("limit", "500"))
                .andExpect(status().isOk());
    }

    @Test
    void lateWithNoLimitStillDefaultsTo20() throws Exception {
        mvc.perform(get("/api/deliveries/late").param("from", "2026-07-01").param("to", "2026-09-21"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(20)));
    }

    @Test
    void severalProblemsInOneRequestProduceSeveralEntries() throws Exception {
        mvc.perform(get("/api/deliveries/late")
                        .param("from", "next-tuesday").param("to", "someday").param("limit", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors", hasSize(3)))
                .andExpect(jsonPath("$.errors[0]").value(FROM_ISO))
                .andExpect(jsonPath("$.errors[1]").value(TO_ISO))
                .andExpect(jsonPath("$.errors[2]").value(LIMIT));
    }

    @Test
    void anOrderErrorAndABadLimitAreReportedTogether() throws Exception {
        mvc.perform(get("/api/deliveries/late")
                        .param("from", "2026-09-21").param("to", "2026-09-01").param("limit", "501"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors", hasSize(2)))
                .andExpect(jsonPath("$.errors[0]").value(ORDER))
                .andExpect(jsonPath("$.errors[1]").value(LIMIT));
    }

    @Test
    void malformedDateIsRejectedOnEveryDateEndpoint() throws Exception {
        for (String path : DATE_ENDPOINTS) {
            mvc.perform(get(path).param("from", "next-tuesday"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors[0]").value(FROM_ISO));
        }
    }

    @Test
    void fromAfterToIsRejectedOnEveryDateEndpoint() throws Exception {
        for (String path : DATE_ENDPOINTS) {
            mvc.perform(get(path).param("from", "2026-09-21").param("to", "2026-09-01"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors[0]").value(ORDER));
        }
    }

    @Test
    void theSpanLimitAppliesToEveryDateEndpoint() throws Exception {
        for (String path : DATE_ENDPOINTS) {
            mvc.perform(get(path).param("from", "2025-09-20").param("to", "2026-09-21"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors[0]").value(SPAN));
            mvc.perform(get(path).param("from", "2025-09-21").param("to", "2026-09-21"))
                    .andExpect(status().isOk());
        }
    }

    @Test
    void validAndDefaultRequestsStillReturn200OnEveryDateEndpoint() throws Exception {
        for (String path : DATE_ENDPOINTS) {
            mvc.perform(get(path)).andExpect(status().isOk());
            mvc.perform(get(path).param("from", "2026-09-01").param("to", "2026-09-21"))
                    .andExpect(status().isOk());
        }
    }

    @Test
    void blankParametersFallBackToTheDefaults() throws Exception {
        mvc.perform(get("/api/kpis").param("from", "").param("to", ""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.from").value("2026-08-22"))
                .andExpect(jsonPath("$.to").value("2026-09-21"));
    }

    @Test
    void endpointsWithoutDateParametersIgnoreThem() throws Exception {
        mvc.perform(get("/api/vendors").param("from", "garbage").param("limit", "0"))
                .andExpect(status().isOk());
    }
}

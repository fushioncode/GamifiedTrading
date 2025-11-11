package com.trovefinance.gamifiedtrading.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public class TradingControllerIntegrationTest {

    @Autowired
    private TestRestTemplate rest;

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    public void buy_and_analytics_flow_and_price_update() throws Exception {
        // create user (expects 201 with JSON body)
        ResponseEntity<String> r = rest.postForEntity("/api/users?username=alice", null, String.class);
        assertThat(r.getStatusCode().value()).isEqualTo(201);
        JsonNode createdUser = mapper.readTree(r.getBody());
        String userId = createdUser.get("userId").asText();
        assertThat(userId).isNotNull();

        // create portfolio
        rest.postForEntity("/api/users/" + userId + "/portfolio", null, Void.class);

        // buy 10 units at price 10 => cost 100
        String buyJson = "{\"assetId\":\"A1\",\"name\":\"Asset1\",\"price\":10.0,\"quantity\":10}";
        ResponseEntity<String> buyResp = rest.postForEntity("/api/users/" + userId + "/trade/buy", new HttpEntity<>(buyJson, headers()), String.class);
        assertThat(buyResp.getStatusCode().is2xxSuccessful()).isTrue();

        // get analytics
        ResponseEntity<String> analyticsResp = rest.getForEntity("/api/users/" + userId + "/analytics", String.class);
        assertThat(analyticsResp.getStatusCode().is2xxSuccessful()).isTrue();
        JsonNode node = mapper.readTree(analyticsResp.getBody());
        double cash = node.get("cashBalance").asDouble();
        double marketValue = node.get("marketValue").asDouble();
        double costBasis = node.get("costBasis").asDouble();
        double unrealized = node.get("unrealizedPnl").asDouble();
        JsonNode allocation = node.get("allocation");

        assertThat(cash).isCloseTo(100000.0 - 100.0, within(0.01));
        assertThat(marketValue).isCloseTo(100.0, within(0.01));
        assertThat(costBasis).isCloseTo(100.0, within(0.01));
        assertThat(unrealized).isCloseTo(0.0, within(0.01));
        assertThat(allocation.get("A1").asDouble()).isCloseTo(100.0, within(0.01));

        // update market price to 12.0 (price-only update quantity=0)
        String priceUpdate = "{\"assetId\":\"A1\",\"name\":\"Asset1\",\"price\":12.0,\"quantity\":0}";
        ResponseEntity<String> upd = rest.postForEntity("/api/users/" + userId + "/portfolio/assets", new HttpEntity<>(priceUpdate, headers()), String.class);
        assertThat(upd.getStatusCode().is2xxSuccessful()).isTrue();

        // analytics again
        ResponseEntity<String> analytics2 = rest.getForEntity("/api/users/" + userId + "/analytics", String.class);
        JsonNode n2 = mapper.readTree(analytics2.getBody());
        double mv2 = n2.get("marketValue").asDouble();
        double cb2 = n2.get("costBasis").asDouble();
        double unreal2 = n2.get("unrealizedPnl").asDouble();
        assertThat(mv2).isCloseTo(120.0, within(0.01));
        assertThat(cb2).isCloseTo(100.0, within(0.01));
        assertThat(unreal2).isCloseTo(20.0, within(0.01));
    }

    @Test
    public void buy_insufficient_funds_returns_bad_request() {
        ResponseEntity<String> r = rest.postForEntity("/api/users?username=bob", null, String.class);
        assertThat(r.getStatusCode().value()).isEqualTo(201);
        String userId = null;
        try { userId = mapper.readTree(r.getBody()).get("userId").asText(); } catch (Exception e) { }
        rest.postForEntity("/api/users/" + userId + "/portfolio", null, Void.class);

        String bigBuy = "{\"assetId\":\"X\",\"name\":\"Huge\",\"price\":1000.0,\"quantity\":200}"; // cost 200k
        ResponseEntity<String> resp = rest.postForEntity("/api/users/" + userId + "/trade/buy", new HttpEntity<>(bigBuy, headers()), String.class);
        assertThat(resp.getStatusCode().value()).isEqualTo(400);
        assertThat(resp.getBody()).contains("Insufficient funds");
    }

    private HttpHeaders headers() {
        HttpHeaders h = new HttpHeaders();
        h.add(HttpHeaders.CONTENT_TYPE, "application/json");
        return h;
    }

    @Test
    public void create_duplicate_username_returns_conflict() throws Exception {
        ResponseEntity<String> first = rest.postForEntity("/api/users?username=dupe", null, String.class);
        assertThat(first.getStatusCode().value()).isEqualTo(201);

        ResponseEntity<String> second = rest.postForEntity("/api/users?username=dupe", null, String.class);
        assertThat(second.getStatusCode().value()).isEqualTo(409);
        assertThat(second.getBody()).contains("username already exists");
    }

    @Test
    public void create_duplicate_portfolio_returns_conflict() throws Exception {
        ResponseEntity<String> r = rest.postForEntity("/api/users?username=portuser", null, String.class);
        assertThat(r.getStatusCode().value()).isEqualTo(201);
        String userId = mapper.readTree(r.getBody()).get("userId").asText();

        ResponseEntity<Void> p1 = rest.postForEntity("/api/users/" + userId + "/portfolio", null, Void.class);
        assertThat(p1.getStatusCode().is2xxSuccessful()).isTrue();

        ResponseEntity<String> p2 = rest.postForEntity("/api/users/" + userId + "/portfolio", null, String.class);
        assertThat(p2.getStatusCode().value()).isEqualTo(409);
        assertThat(p2.getBody()).contains("maximum portfolio reached");
    }

    // tiny helper for AssertJ delta
    private org.assertj.core.data.Offset<Double> within(double d) {
        return org.assertj.core.data.Offset.offset(d);
    }
}

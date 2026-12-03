package com.retail.cart;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.retail.cart.dto.AddItemRequest;
import com.retail.cart.model.ItemAction;
import com.retail.cart.model.OneTimePrice;
import com.retail.cart.repository.SalesRecordRepository;
import com.retail.cart.repository.ShoppingCartRepository;
import com.retail.cart.service.ShoppingCartService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.SpyBean;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class ShoppingCartIntegrationTest {

    @Container
    @ServiceConnection
    static MongoDBContainer mongoDBContainer = new MongoDBContainer("mongo:7.0");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ShoppingCartRepository cartRepository;

    @SpyBean
    private SalesRecordRepository salesRepository;

    @Autowired
    private ShoppingCartService cartService;

    @BeforeEach
    void cleanDatabase() {
        cartRepository.deleteAll();
        salesRepository.deleteAll();
    }

    @Test
    void fullCartLifecycle_AddGetStatsRemoveAndEvict_Success() throws Exception {
        String customerId = "customer-99";
        String addPayload = """
                [
                  {
                    "offerId": "offer-phillips-tv-55",
                    "action": "ADD",
                    "prices": [
                      {
                        "type": "ONE_TIME",
                        "value": 899.99
                      },
                      {
                        "type": "RECURRING",
                        "value": 14.99,
                        "recurrenceCount": 12,
                        "recurrenceUnit": "MONTHS"
                      }
                    ]
                  }
                ]
                """;

        // 1. Add item(s) to cart
        MvcResult addResult = mockMvc.perform(post("/api/v1/carts/{customerId}/items", customerId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(addPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.customerId").value(customerId))
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].offerId").value("offer-phillips-tv-55"))
                .andExpect(jsonPath("$.items[0].prices.length()").value(2))
                .andReturn();

        JsonNode responseJson = objectMapper.readTree(addResult.getResponse().getContentAsString());
        String itemId = responseJson.get("items").get(0).get("itemId").asText();

        // 2. Get cart content
        mockMvc.perform(get("/api/v1/carts/{customerId}", customerId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].itemId").value(itemId));

        // 3. Check statistics
        Instant start = Instant.now().minus(1, ChronoUnit.HOURS);
        Instant end = Instant.now().plus(1, ChronoUnit.HOURS);

        mockMvc.perform(get("/api/v1/carts/statistics")
                        .param("offerId", "offer-phillips-tv-55")
                        .param("action", "ADD")
                        .param("start", start.toString())
                        .param("end", end.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count").value(1));

        // 4. Remove specific item
        mockMvc.perform(delete("/api/v1/carts/{customerId}/items/{itemId}", customerId, itemId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items").isEmpty());

        // 5. Evict entire cart
        mockMvc.perform(delete("/api/v1/carts/{customerId}", customerId))
                .andExpect(status().isNoContent());

        assertThat(cartRepository.findByCustomerId(customerId)).isEmpty();
    }

    @Test
    void validationRules_RejectInvalidPayloadsWith400() throws Exception {
        // Case 1: Empty items array
        mockMvc.perform(post("/api/v1/carts/cust-1/items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("[]"))
                .andExpect(status().isBadRequest());

        // Case 2: Empty prices list
        String emptyPricesJson = """
                [
                  {
                    "offerId": "offer-1",
                    "action": "ADD",
                    "prices": []
                  }
                ]
                """;
        mockMvc.perform(post("/api/v1/carts/cust-1/items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(emptyPricesJson))
                .andExpect(status().isBadRequest());

        // Case 3: Null element inside prices list
        String nullPriceElementJson = """
                [
                  {
                    "offerId": "offer-1",
                    "action": "ADD",
                    "prices": [null]
                  }
                ]
                """;
        mockMvc.perform(post("/api/v1/carts/cust-1/items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(nullPriceElementJson))
                .andExpect(status().isBadRequest());

        // Case 4: Recurring price missing recurrenceCount & negative price value
        String invalidRecurringJson = """
                [
                  {
                    "offerId": "offer-1",
                    "action": "MODIFY",
                    "prices": [
                      {
                        "type": "RECURRING",
                        "value": -10.00,
                        "recurrenceUnit": "MONTHS"
                      }
                    ]
                  }
                ]
                """;
        mockMvc.perform(post("/api/v1/carts/cust-1/items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidRecurringJson))
                .andExpect(status().isBadRequest());
    }

    @Test
    void acidTransaction_WhenSalesRecordFails_RollsBackCartSave() {
        String customerId = "acid-test-customer";

        OneTimePrice price = new OneTimePrice();
        price.setValue(new BigDecimal("-199.99"));

        AddItemRequest request = new AddItemRequest();
        request.setOfferId("offer-acid-check");
        request.setAction(ItemAction.ADD);
        request.setPrices(List.of(price));

        doThrow(new RuntimeException("Simulated DB failure on sales_records"))
                .when(salesRepository).saveAll(anyList());

        assertThatThrownBy(() -> cartService.addItems(customerId, List.of(request)))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Simulated DB failure");

        assertThat(cartRepository.findByCustomerId(customerId)).isEmpty();
    }
}

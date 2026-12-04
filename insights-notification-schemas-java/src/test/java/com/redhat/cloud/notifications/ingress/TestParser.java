package com.redhat.cloud.notifications.ingress;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class TestParser {

    ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void testActionSerialization() {
        UUID id = UUID.randomUUID();
        Action targetAction = new Action.ActionBuilder()
                .withId(id)
                .withVersion("v1.1.0")
                .withBundle("my-bundle")
                .withApplication("Policies")
                .withTimestamp(LocalDateTime.now())
                .withEventType("Any")
                .withOrgId("testTenant")
                .withSeverity("Important")
                .withContext(
                        new Context.ContextBuilder()
                                .withAdditionalProperty("user_id", "123456-7890")
                                .withAdditionalProperty("user_name", "foobar")
                                .build()
                )
                .withEvents(List.of(
                        new Event.EventBuilder()
                                .withMetadata(new Metadata())
                                .withPayload(
                                        new Payload.PayloadBuilder()
                                                .withAdditionalProperty("k", "v")
                                                .withAdditionalProperty("k2", "v2")
                                                .withAdditionalProperty("k3", "v")
                                                .build()
                                ).build(),
                        new Event.EventBuilder()
                                .withMetadata(new Metadata())
                                .withPayload(
                                        new Payload.PayloadBuilder()
                                                .withAdditionalProperty("k", "b")
                                                .withAdditionalProperty("k2", "b2")
                                                .withAdditionalProperty("k3", "b")
                                                .build()
                                ).build()
                ))
                .withRecipientsAuthorizationCriterion(new RecipientsAuthorizationCriterion.RecipientsAuthorizationCriterionBuilder()
                    .withId("1234")
                    .withRelation("relation_1")
                    .withType(new Type.TypeBuilder()
                        .withName("type_name")
                        .withNamespace("type_namespace")
                        .build())
                    .build())
                .build();

        String serializedAction = Parser.encode(targetAction);
        Action deserializedAction = Parser.decode(serializedAction);

        assertNotNull(deserializedAction);
        assertEquals(targetAction.getAccountId(), deserializedAction.getAccountId());
        assertEquals(id, targetAction.getId());
        assertEquals("Important", deserializedAction.getSeverity());
        assertEquals("123456-7890", deserializedAction.getContext().getAdditionalProperties().get("user_id"));
        assertEquals("foobar", deserializedAction.getContext().getAdditionalProperties().get("user_name"));

        assertEquals(2, deserializedAction.getEvents().size());
        assertEquals("v2", deserializedAction.getEvents().get(0).getPayload().getAdditionalProperties().get("k2"));
        assertEquals("b2", deserializedAction.getEvents().get(1).getPayload().getAdditionalProperties().get("k2"));
        assertEquals("1234", deserializedAction.getRecipientsAuthorizationCriterion().getId());
        assertEquals("relation_1", deserializedAction.getRecipientsAuthorizationCriterion().getRelation());
        assertEquals("type_name", deserializedAction.getRecipientsAuthorizationCriterion().getType().getName());
        assertEquals("type_namespace", deserializedAction.getRecipientsAuthorizationCriterion().getType().getNamespace());
    }

    @Test
    void deserializeWithStringContextAndPayload() {
        String serializedWithoutRecipients = "{\"bundle\":\"my-bundle\",\"application\":\"Policies\",\"event_type\":\"Any\",\"timestamp\":\"2021-08-24T16:36:31.806149\",\"org_id\":\"testTenant\",\"context\":\"{\\\"user_id\\\":\\\"123456-7890\\\",\\\"user_name\\\":\\\"foobar\\\"}\",\"events\":[{\"metadata\":{},\"payload\":\"{\\\"k2\\\":\\\"v2\\\",\\\"k3\\\":\\\"v\\\",\\\"k\\\":\\\"v\\\"}\"},{\"metadata\":{},\"payload\":\"{\\\"k2\\\":\\\"b2\\\",\\\"k3\\\":\\\"b\\\",\\\"k\\\":\\\"b\\\"}\"}]}\n";
        Action deserializedAction = Parser.decode(serializedWithoutRecipients);
        assertNotNull(deserializedAction);
        assertEquals("123456-7890", deserializedAction.getContext().getAdditionalProperties().get("user_id"));
        assertEquals("foobar", deserializedAction.getContext().getAdditionalProperties().get("user_name"));

        assertEquals(2, deserializedAction.getEvents().size());
        assertEquals("v2", deserializedAction.getEvents().get(0).getPayload().getAdditionalProperties().get("k2"));
        assertEquals("b2", deserializedAction.getEvents().get(1).getPayload().getAdditionalProperties().get("k2"));
        assertEquals("2.0.0", deserializedAction.getVersion());
    }

    @Test
    void deserializeWithStringContextAndPayloadAndIdAndRecipientsAuthorizationCriterion() {
        String serializedWithoutRecipients = "{\"id\": \"f81d4fae-7dec-11d0-a765-00a0c91e6bf6\",\"bundle\":\"my-bundle\",\"application\":\"Policies\",\"event_type\":\"Any\",\"timestamp\":\"2021-08-24T16:36:31.806149\",\"org_id\":\"testTenant\",\"severity\":\"None\",\"context\":\"{\\\"user_id\\\":\\\"123456-7890\\\",\\\"user_name\\\":\\\"foobar\\\"}\",\"recipients_authorization_criterion\":{\"id\":\"abc1\",\"relation\":\"rel1\",\"type\":{\"name\":\"type_name\",\"namespace\":\"type_namespace\"}},\"events\":[{\"metadata\":{},\"payload\":\"{\\\"k2\\\":\\\"v2\\\",\\\"k3\\\":\\\"v\\\",\\\"k\\\":\\\"v\\\"}\"},{\"metadata\":{},\"payload\":\"{\\\"k2\\\":\\\"b2\\\",\\\"k3\\\":\\\"b\\\",\\\"k\\\":\\\"b\\\"}\"}]}\n";
        Action deserializedAction = Parser.decode(serializedWithoutRecipients);
        assertNotNull(deserializedAction);
        assertEquals("123456-7890", deserializedAction.getContext().getAdditionalProperties().get("user_id"));
        assertEquals("foobar", deserializedAction.getContext().getAdditionalProperties().get("user_name"));
        assertEquals(UUID.fromString("f81d4fae-7dec-11d0-a765-00a0c91e6bf6"), deserializedAction.getId());

        assertEquals(2, deserializedAction.getEvents().size());
        assertEquals("v2", deserializedAction.getEvents().get(0).getPayload().getAdditionalProperties().get("k2"));
        assertEquals("b2", deserializedAction.getEvents().get(1).getPayload().getAdditionalProperties().get("k2"));
        assertEquals("2.0.0", deserializedAction.getVersion());

        assertEquals("abc1", deserializedAction.getRecipientsAuthorizationCriterion().getId());
        assertEquals("rel1", deserializedAction.getRecipientsAuthorizationCriterion().getRelation());
        assertEquals("type_name", deserializedAction.getRecipientsAuthorizationCriterion().getType().getName());
        assertEquals("type_namespace", deserializedAction.getRecipientsAuthorizationCriterion().getType().getNamespace());
    }

    @Test
    void shouldWorkDeserializingWithoutMetadata() {
        String serializedWithoutMetadata = "{\"version\":\"v1.1.0\",\"bundle\":\"rhel\",\"application\":\"patch\",\"event_type\":\"new-advisory\",\"timestamp\":\"2022-07-05T08:47:39Z\",\"org_id\":\"6089719\",\"context\":{\"inventory_id\":\"e1e39f6d-9bfb-49a8-b0cb-e7a4255f54ba\"},\"events\":[{\"payload\":{\"advisory_id\":160818,\"advisory_name\":\"RHBA-2020:3897\",\"advisory_type\":\"bugfix\",\"synopsis\":\"screen bug fix and enhancement update\"}},{\"payload\":{\"advisory_id\":1700383,\"advisory_name\":\"RHSA-2021:0742\",\"advisory_type\":\"security\",\"synopsis\":\"Important: screen security update\"}}]}";
        Action deserializedAction = Parser.decode(serializedWithoutMetadata);
        assertNotNull(deserializedAction);
        for (Event event : deserializedAction.getEvents()) {
            assertNotNull(event.getMetadata());
        }
    }

    @Test
    void shouldFailWithoutARequiredFieldForRecipientsAuthorizationCriterion() throws JsonProcessingException {
        String template = "{\"id\": \"f81d4fae-7dec-11d0-a765-00a0c91e6bf6\",\"bundle\":\"my-bundle\",\"application\":\"Policies\",\"event_type\":\"Any\",\"timestamp\":\"2021-08-24T16:36:31.806149\",\"org_id\":\"testTenant\",\"severity\":\"Undefined\",\"context\":\"{\\\"user_id\\\":\\\"123456-7890\\\",\\\"user_name\\\":\\\"foobar\\\"}\",\"recipients_authorization_criterion\":{\"id\":\"abc1\",\"relation\":\"rel1\",\"type\":{\"name\":\"type_name\",\"namespace\":\"type_namespace\"}},\"events\":[{\"metadata\":{},\"payload\":\"{\\\"k2\\\":\\\"v2\\\",\\\"k3\\\":\\\"v\\\",\\\"k\\\":\\\"v\\\"}\"},{\"metadata\":{},\"payload\":\"{\\\"k2\\\":\\\"b2\\\",\\\"k3\\\":\\\"b\\\",\\\"k\\\":\\\"b\\\"}\"}]}\n";

        // required
        testRequiredField("recipients_authorization_criterion.id", true, template);
        testRequiredField("recipients_authorization_criterion.relation", true, template);
        testRequiredField("recipients_authorization_criterion.type", true, template);
        testRequiredField("recipients_authorization_criterion.type.name", true, template);
        testRequiredField("recipients_authorization_criterion.type.namespace", true, template);

        // optional
        testRequiredField("recipients_authorization_criterion", false, template);
    }

    @Test
    void shouldFailWithoutARequiredField() throws JsonProcessingException {
        String template = "{\"recipients\":[], \"bundle\":\"a-bundle\", \"application\":\"Policies\",\"event_type\":\"Any\",\"timestamp\":\"2021-08-24T16:36:31.806149\",\"account_id\":\"testTenant\",\"org_id\":\"testTenant\",\"severity\":\"Important\",\"context\":\"{\\\"user_id\\\":\\\"123456-7890\\\",\\\"user_name\\\":\\\"foobar\\\"}\",\"events\":[{\"metadata\":{},\"payload\":\"{\\\"k2\\\":\\\"v2\\\",\\\"k3\\\":\\\"v\\\",\\\"k\\\":\\\"v\\\"}\"},{\"metadata\":{},\"payload\":\"{\\\"k2\\\":\\\"b2\\\",\\\"k3\\\":\\\"b\\\",\\\"k\\\":\\\"b\\\"}\"}]}\n";

        // required
        testRequiredField("org_id", true, template);
        testRequiredField("bundle", true, template);
        testRequiredField("application", true, template);
        testRequiredField("event_type", true, template);
        testRequiredField("timestamp", true, template);
        testRequiredField("events", true, template);
        testRequiredField("events.0.payload", true, template);

        // optional
        testRequiredField("context", false, template);
        testRequiredField("account_id", false, template);
        testRequiredField("severity", false, template);
        testRequiredField("events.0.metadata", false, template);
        testRequiredField("recipients", false, template);
    }

     @Test
     void shouldHaveDefaultValuesWhenNotSet() {
         Action action = getValidAction();
         action.setContext(null);
         action.setRecipients(null);
         action.setVersion(null);

         Action otherAction = Parser.decode(Parser.encode(action));

         assertNotNull(otherAction.getContext());
         assertNotNull(otherAction.getRecipients());
         assertEquals("2.0.0", otherAction.getVersion());

         action = getValidAction();
         action.getRecipients().get(0).setIgnoreUserPreferences(null);
         action.getRecipients().get(0).setOnlyAdmins(null);
         action.getRecipients().get(0).setGroups(null);
         action.getRecipients().get(0).setUsers(null);
         action.getRecipients().get(0).setEmails(null);

         otherAction = Parser.decode(Parser.encode(action));

         assertEquals(Boolean.FALSE, otherAction.getRecipients().get(0).getIgnoreUserPreferences());
         assertEquals(Boolean.FALSE, otherAction.getRecipients().get(0).getOnlyAdmins());
         assertEquals(List.of(), otherAction.getRecipients().get(0).getGroups());
         assertEquals(List.of(), otherAction.getRecipients().get(0).getUsers());
         assertEquals(List.of(), otherAction.getRecipients().get(0).getEmails());
     }

    @Test
    void shouldSerializeAndDeserializeInternalUsersInRecipients() {
        Action action = new Action.ActionBuilder()
                .withBundle("my-bundle")
                .withApplication("Policies")
                .withEventType("Any")
                .withTimestamp(LocalDateTime.now())
                .withOrgId("testTenant")
                .withContext(new Context.ContextBuilder().build())
                .withRecipients(List.of(
                        new Recipient.RecipientBuilder()
                                .withInternalUsers(new InternalUsers.InternalUsersBuilder()
                                        .withEmails(List.of("internal@redhat.com"))
                                        .withUsernames(List.of("rhuser1", "rhuser2"))
                                        .build())
                                .build()
                ))
                .withEvents(List.of(
                        new Event.EventBuilder()
                                .withMetadata(new Metadata())
                                .withPayload(new Payload.PayloadBuilder().build())
                                .build()
                ))
                .build();

        Action deserializedAction = Parser.decode(Parser.encode(action));

        assertNotNull(deserializedAction);
        InternalUsers internalUsers = deserializedAction.getRecipients().get(0).getInternalUsers();
        assertNotNull(internalUsers);
        assertEquals(List.of("internal@redhat.com"), internalUsers.getEmails());
        assertEquals(List.of("rhuser1", "rhuser2"), internalUsers.getUsernames());
    }

    @Test
    void shouldDefaultInternalUsersListsToEmptyWhenNotSet() {
        Action action = getValidAction();
        action.getRecipients().get(0).setInternalUsers(
                new InternalUsers.InternalUsersBuilder().build());

        Action deserializedAction = Parser.decode(Parser.encode(action));

        InternalUsers internalUsers = deserializedAction.getRecipients().get(0).getInternalUsers();
        assertNotNull(internalUsers);
        assertEquals(List.of(), internalUsers.getEmails());
        assertEquals(List.of(), internalUsers.getUsernames());
    }

    @Test
    void shouldRejectUnknownPropertyInInternalUsersWhenDeserializingOrValidating() {
        String jsonAction = "{\"bundle\":\"my-bundle\",\"application\":\"Policies\",\"event_type\":\"Any\",\"timestamp\":\"2021-08-24T16:36:31.806149\",\"org_id\":\"testTenant\",\"context\":{},\"recipients\":[{\"internal_users\":{\"emails\":[\"a@b.com\"],\"usernames\":[\"user1\"],\"unknown\":\"x\"}}],\"events\":[{\"metadata\":{},\"payload\":{}}]}";
        assertThrows(ParsingException.class, () -> Parser.decode(jsonAction));
        assertThrows(ParsingException.class, () -> Parser.validate(jsonAction));
    }

     @Test
     void shouldNotAcceptExtraPropertiesAtEventLevelWhenDeserializingAndFailIfSerializingOrValidating() {
         String jsonAction = "{\"bundle\": \"rhel\", \"application\": \"advisor\", \"event_type\": \"new-recommendation\", \"timestamp\": \"2022-05-02T19:47:15.626507+00:00\", \"account_id\": \"6089719\", \"severity\": \"None\", \"context\": {}, \"events\": [{\"metadata\": {}, \"payload\": {}, \"report_url\": \"https://console.redhat.com/insights/advisor/recommendations/hardening_grub|GRUB_HARDENING_3/4c548b3c-b816-4d69-97cf-d8046fc10139\"}, {\"metadata\": {}, \"payload\": {}, \"report_url\": \"https://console.redhat.com/insights/advisor/recommendations/insights_core_egg_not_up2date|INSIGHTS_CORE_EGG_NOT_UP2DATE/4c548b3c-b816-4d69-97cf-d8046fc10139\"}, {\"metadata\": {}, \"payload\": {}, \"report_url\": \"https://console.redhat.com/insights/advisor/recommendations/wrong_tuned_profile|WRONG_TUNED_PROFILE_USED_FOR_VIRTUAL_GUEST/4c548b3c-b816-4d69-97cf-d8046fc10139\"}]}";
         assertThrows(ParsingException.class, () -> Parser.decode(jsonAction));
         assertThrows(ParsingException.class, () -> Parser.validate(jsonAction));
     }

    @Test
    void shouldAcceptTimestampWith00OffsetWhenDeserializingAndValidating() {
        String jsonAction = "{\"version\":\"v1.1.0\",\"bundle\":\"rhel\",\"application\":\"compliance\",\"event_type\":\"compliance-below-threshold\",\"timestamp\":\"2022-05-02T17:30:54+00:00\",\"org_id\":\"6089719\",\"severity\":\"None\",\"events\":[{\"metadata\":{},\"payload\": {}}],\"context\": {},\"recipients\":[]}";
        Action action = Parser.decode(jsonAction);
        assertEquals(LocalDateTime.of(2022, 5, 2, 17, 30 ,54), action.getTimestamp());

        assertDoesNotThrow(() -> Parser.validate(jsonAction));
    }

    @Test
    void testWorkspaceId() {
        UUID workspaceId = UUID.randomUUID();

        Action actionWithWorkspaceId = new Action.ActionBuilder()
                .withBundle("my-bundle")
                .withApplication("my-app")
                .withEventType("my-event")
                .withTimestamp(LocalDateTime.now())
                .withOrgId("my-org")
                .withWorkspaceId(workspaceId)
                .withEvents(List.of(
                        new Event.EventBuilder()
                                .withMetadata(new Metadata())
                                .withPayload(new Payload.PayloadBuilder().withAdditionalProperty("k", "v").build())
                                .build()
                ))
                .build();

        String serialized = Parser.encode(actionWithWorkspaceId);
        Action deserialized = Parser.decode(serialized);
        assertEquals(workspaceId, deserialized.getWorkspaceId());

        // workspace_id is optional
        Action actionWithoutWorkspaceId = new Action.ActionBuilder()
                .withBundle("my-bundle")
                .withApplication("my-app")
                .withEventType("my-event")
                .withTimestamp(LocalDateTime.now())
                .withOrgId("my-org")
                .withEvents(List.of(
                        new Event.EventBuilder()
                                .withMetadata(new Metadata())
                                .withPayload(new Payload.PayloadBuilder().withAdditionalProperty("k", "v").build())
                                .build()
                ))
                .build();

        assertDoesNotThrow(() -> Parser.encode(actionWithoutWorkspaceId));
    }

    @Test
    void testWorkspaceIdFromJson() {
        // workspace_id is provided by upstream services as a UUID v7 (version nibble "7").
        // It is handled as a regular java.util.UUID; we never generate it here.
        String workspaceIdString = "0192f1e2-3d4c-7a8b-9c0d-1e2f3a4b5c6d";
        UUID workspaceId = UUID.fromString(workspaceIdString);
        String json = "{\"bundle\":\"my-bundle\",\"application\":\"my-app\",\"event_type\":\"my-event\",\"timestamp\":\"2024-01-01T00:00:00\",\"org_id\":\"my-org\",\"workspace_id\":\"" + workspaceIdString + "\",\"events\":[{\"payload\":{}}]}";
        Action action = Parser.decode(json);
        assertEquals(workspaceId, action.getWorkspaceId());
        // Sanity check that the example really is a v7 UUID.
        assertEquals(7, action.getWorkspaceId().version());
    }

    @Test
    void testWithoutWorkspaceIdFromJson() {
        // Upstream payloads that predate / omit workspace_id must still decode and validate.
        String json = "{\"bundle\":\"my-bundle\",\"application\":\"my-app\",\"event_type\":\"my-event\",\"timestamp\":\"2024-01-01T00:00:00\",\"org_id\":\"my-org\",\"events\":[{\"payload\":{}}]}";
        Action action = assertDoesNotThrow(() -> Parser.decode(json));
        assertNull(action.getWorkspaceId());
        // An Action without a workspace_id is valid.
        assertDoesNotThrow(() -> Parser.validate(action));
    }

    @Test
    void testInvalidWorkspaceIdFromJsonFails() {
        // A workspace_id that is not a UUID must be rejected by schema validation.
        String json = "{\"bundle\":\"my-bundle\",\"application\":\"my-app\",\"event_type\":\"my-event\",\"timestamp\":\"2024-01-01T00:00:00\",\"org_id\":\"my-org\",\"workspace_id\":\"not-a-uuid\",\"events\":[{\"payload\":{}}]}";
        assertThrows(ParsingException.class, () -> Parser.decode(json));
    }

    @Test
    void shouldFailWithoutRequiredFieldsWhenSerializing() throws JsonProcessingException {
        Action action = getValidAction();
        testParserEncode(action, false);

        // required
        action = getValidAction();
        action.setBundle(null);
        testParserEncode(action, true);

        action = getValidAction();
        action.setApplication(null);
        testParserEncode(action, true);

        action = getValidAction();
        action.setEventType(null);
        testParserEncode(action, true);

        action = getValidAction();
        action.setTimestamp(null);
        testParserEncode(action, true);

        action = getValidAction();
        action.setEvents(null);
        testParserEncode(action, true);

        action = getValidAction();
        action.getEvents().get(0).setPayload(null);
        testParserEncode(action, true);

        action = getValidAction();
        action.setOrgId(null);
        testParserEncode(action, true);

        // optional
        action = getValidAction();
        action.setContext(null);
        testParserEncode(action, false);

        action = getValidAction();
        action.getEvents().get(0).setMetadata(null);
        testParserEncode(action, false);

        action = getValidAction();
        action.setRecipients(null);
        testParserEncode(action, false);

        action = getValidAction();
        action.setSeverity(null);
        testParserEncode(action, false);

        // no workspace_id
        action = getValidAction();
        action.setWorkspaceId(null);
        testParserEncode(action, false);

        // no account_id
        action = getValidAction();
        action.setAccountId(null);
        testParserEncode(action, false);

        // no org_id and account_id
        action = getValidAction();
        action.setAccountId(null);
        action.setOrgId(null);
        testParserEncode(action, true);
    }

    @Test
    void shouldDeserializeISO8601Dates() {
        testDate(
                "2020-07-14T13:22:10Z",
                LocalDateTime.of(
                        2020,
                        7,
                        14,
                        13,
                        22,
                        10
                )
        );

        testDate(
                "2020-07-14T13:22:10.133",
                LocalDateTime.of(
                        2020,
                        7,
                        14,
                        13,
                        22,
                        10,
                        133000000
                )
        );

        testDate(
                "2011-12-03T10:15:30+00:00",
                LocalDateTime.of(
                        2011,
                        12,
                        3,
                        10,
                        15,
                        30
                )
        );
    }

    @Test
    void shouldTransformDatesToUtc() {
        // Dates with offset should be transformed to utc (i.e. without the offset)
        testDate(
                "2011-12-03T10:15:30+03:00",
                LocalDateTime.of(
                        2011,
                        12,
                        3,
                        7,
                        15,
                        30
                )
        );

        testDate(
                "2011-12-03T01:15:30+03:15:15",
                LocalDateTime.of(
                        2011,
                        12,
                        2,
                        22,
                        0,
                        15
                )
        );
    }

    @Test
    void shouldAcceptNullAccountIdOnlyIfOrgIdIsSet() {
        assertNotNull(Parser.decode("{\"version\":\"v1.1.0\",\"bundle\":\"rhel\",\"application\":\"myapp\",\"event_type\":\"my-event\",\"timestamp\":\"2022-08-31T12:43:42Z\",\"account_id\":null,\"context\":{\"inventory_id\":\"b512425e-acb0-3360-86d6-c2fbe3676c63\",\"display_name\":\"my-cool-name\",\"host_url\":\"\"},\"events\":[{\"metadata\":{},\"payload\":{\"advisory_id\":2432324,\"advisory_name\":\"ADVISORY-1337\",\"advisory_type\":\"bugfix\",\"synopsis\":\"foobar\"}}],\"org_id\":\"007\"}"));
        assertThrows(Exception.class,
                () -> Parser.decode("{\"version\":\"v1.1.0\",\"bundle\":\"rhel\",\"application\":\"myapp\",\"event_type\":\"my-event\",\"timestamp\":\"2022-08-31T12:43:42Z\",\"account_id\":null,\"context\":{\"inventory_id\":\"b512425e-acb0-3360-86d6-c2fbe3676c63\",\"display_name\":\"my-cool-name\",\"host_url\":\"\"},\"events\":[{\"metadata\":{},\"payload\":{\"advisory_id\":2432324,\"advisory_name\":\"ADVISORY-1337\",\"advisory_type\":\"bugfix\",\"synopsis\":\"foobar\"}}]}")
        );
    }

    /**
     * Validate that when an "action-out" that is properly built is validated,
     * it doesn't generate any validation errors.
     */
    @Test
    void validParseableActionOut() {
        final UUID id = UUID.randomUUID();
        final Action targetAction = new Action.ActionBuilder()
                .withId(id)
                .withVersion("v1.1.0")
                .withBundle("my-bundle")
                .withApplication("Policies")
                .withTimestamp(LocalDateTime.now())
                .withEventType("Any")
                .withOrgId("testTenant")
                .withAccountId("account-id")
                .withSeverity("Critical")
                .withContext(
                        new Context.ContextBuilder()
                                .withAdditionalProperty("user_id", "123456-7890")
                                .withAdditionalProperty("user_name", "foobar")
                                .build()
                )
                .withEvents(List.of(
                        new Event.EventBuilder()
                                .withMetadata(new Metadata())
                                .withPayload(
                                        new Payload.PayloadBuilder()
                                                .withAdditionalProperty("k", "v")
                                                .withAdditionalProperty("k2", "v2")
                                                .withAdditionalProperty("k3", "v")
                                                .build()
                                ).build(),
                        new Event.EventBuilder()
                                .withMetadata(new Metadata())
                                .withPayload(
                                        new Payload.PayloadBuilder()
                                                .withAdditionalProperty("k", "b")
                                                .withAdditionalProperty("k2", "b2")
                                                .withAdditionalProperty("k3", "b")
                                                .build()
                                ).build()
                ))
                .withRecipientsAuthorizationCriterion(new RecipientsAuthorizationCriterion.RecipientsAuthorizationCriterionBuilder()
                    .withId("1234")
                    .withRelation("relation_1")
                    .withType(new Type.TypeBuilder()
                        .withName("type_name")
                        .withNamespace("type_namespace")
                        .build())
                    .build())
                .build();

        final ActionOut targetActionOut = new ActionOut.ActionOutBuilder()
                .withId(targetAction.getId())
                .withVersion(targetAction.getVersion())
                .withBundle(targetAction.getBundle())
                .withApplication(targetAction.getApplication())
                .withTimestamp(targetAction.getTimestamp())
                .withEventType(targetAction.getEventType())
                .withOrgId(targetAction.getOrgId())
                .withAccountId(targetAction.getAccountId())
                .withSeverity(targetAction.getSeverity())
                .withContext(targetAction.getContext())
                .withEvents(targetAction.getEvents())
                .withRecipientsAuthorizationCriterion(targetAction.getRecipientsAuthorizationCriterion())
                .withSource(
                        new Source.SourceBuilder()
                                .withApplication(
                                        new Application.ApplicationBuilder()
                                                .withDisplayName("action-display-name")
                                                .build()
                                )
                                .withBundle(
                                        new Bundle.BundleBuilder()
                                                .withDisplayName("bundle-display-name")
                                                .build()
                                )
                                .withEventType(
                                        new EventType.EventTypeBuilder()
                                                .withDisplayName("event-type-display-name")
                                                .build()
                                )
                                .build()
                )
                .build();

        Parser.validate(targetActionOut);
    }

    /**
     * Validates that when an "action-out" that is properly built, even if it
     * has an empty source, doesn't generate any validation errors when
     * validating.
     */
    @Test
    void validParseableActionOutEmptySource() {
        final UUID id = UUID.randomUUID();
        final Action targetAction = new Action.ActionBuilder()
                .withId(id)
                .withVersion("v1.1.0")
                .withBundle("my-bundle")
                .withApplication("Policies")
                .withTimestamp(LocalDateTime.now())
                .withEventType("Any")
                .withOrgId("testTenant")
                .withAccountId("test-account-id")
                .withSeverity("Critical")
                .withContext(
                        new Context.ContextBuilder()
                                .withAdditionalProperty("user_id", "123456-7890")
                                .withAdditionalProperty("user_name", "foobar")
                                .build()
                )
                .withEvents(List.of(
                        new Event.EventBuilder()
                                .withMetadata(new Metadata())
                                .withPayload(
                                        new Payload.PayloadBuilder()
                                                .withAdditionalProperty("k", "v")
                                                .withAdditionalProperty("k2", "v2")
                                                .withAdditionalProperty("k3", "v")
                                                .build()
                                ).build(),
                        new Event.EventBuilder()
                                .withMetadata(new Metadata())
                                .withPayload(
                                        new Payload.PayloadBuilder()
                                                .withAdditionalProperty("k", "b")
                                                .withAdditionalProperty("k2", "b2")
                                                .withAdditionalProperty("k3", "b")
                                                .build()
                                ).build()
                ))
                .build();

        final ActionOut targetActionOut = new ActionOut.ActionOutBuilder()
                .withId(targetAction.getId())
                .withVersion(targetAction.getVersion())
                .withBundle(targetAction.getBundle())
                .withApplication(targetAction.getApplication())
                .withTimestamp(targetAction.getTimestamp())
                .withEventType(targetAction.getEventType())
                .withOrgId(targetAction.getOrgId())
                .withAccountId(targetAction.getAccountId())
                .withSeverity(targetAction.getSeverity())
                .withContext(targetAction.getContext())
                .withEvents(targetAction.getEvents())
                .withSource(
                        new Source.SourceBuilder()
                                .build()
                )
                .build();

        Parser.validate(targetActionOut);
    }


    /**
     * Tests that a "property is missing but is required" validation error is
     * returned when an empty application object is present inside the source
     * key in an "action-out".
     */
    @Test
    void validParseableActionOutMissingApplication() {
        final UUID id = UUID.randomUUID();
        final Action targetAction = new Action.ActionBuilder()
                .withId(id)
                .withVersion("v1.1.0")
                .withBundle("my-bundle")
                .withApplication("Policies")
                .withTimestamp(LocalDateTime.now())
                .withEventType("Any")
                .withOrgId("testTenant")
                .withContext(
                        new Context.ContextBuilder()
                                .withAdditionalProperty("user_id", "123456-7890")
                                .withAdditionalProperty("user_name", "foobar")
                                .build()
                )
                .withEvents(List.of(
                        new Event.EventBuilder()
                                .withMetadata(new Metadata())
                                .withPayload(
                                        new Payload.PayloadBuilder()
                                                .withAdditionalProperty("k", "v")
                                                .withAdditionalProperty("k2", "v2")
                                                .withAdditionalProperty("k3", "v")
                                                .build()
                                ).build(),
                        new Event.EventBuilder()
                                .withMetadata(new Metadata())
                                .withPayload(
                                        new Payload.PayloadBuilder()
                                                .withAdditionalProperty("k", "b")
                                                .withAdditionalProperty("k2", "b2")
                                                .withAdditionalProperty("k3", "b")
                                                .build()
                                ).build()
                ))
                .build();

        final ActionOut targetActionOut = new ActionOut.ActionOutBuilder()
                .withId(targetAction.getId())
                .withVersion(targetAction.getVersion())
                .withBundle(targetAction.getBundle())
                .withApplication(targetAction.getApplication())
                .withTimestamp(targetAction.getTimestamp())
                .withEventType(targetAction.getEventType())
                .withOrgId(targetAction.getOrgId())
                .withContext(targetAction.getContext())
                .withEvents(targetAction.getEvents())
                .withSource(
                        new Source.SourceBuilder()
                                .withApplication(
                                        new Application.ApplicationBuilder()
                                                .build()
                                )
                                .withBundle(
                                        new Bundle.BundleBuilder()
                                                .withDisplayName("bundle-display-name")
                                                .build()
                                )
                                .withEventType(
                                        new EventType.EventTypeBuilder()
                                                .withDisplayName("event-type-display-name")
                                                .build()
                                )
                                .build()
                )
                .build();

        final ParsingException exception = Assertions.assertThrows(
                ParsingException.class,
                () -> Parser.validate(targetActionOut),
                "exception expected, got none"
        );

        Assertions.assertEquals(1, exception.getValidationMessages().size(), "one validation exception expected");

        for (final var validationMessage : exception.getValidationMessages()) {
            Assertions.assertEquals("$.source.application: required property 'display_name' not found", validationMessage.getMessage(), "unexpected validation message");
        }
    }

    /**
     * Tests that when an "action-out" which contains a source along with an
     * application with an empty display name gets validated, a "minimum length"
     * validation error is returned.
     */
    @Test
    void validParseableActionOutMissingApplicationDisplayName() {
        final UUID id = UUID.randomUUID();
        final Action targetAction = new Action.ActionBuilder()
                .withId(id)
                .withVersion("v1.1.0")
                .withBundle("my-bundle")
                .withApplication("Policies")
                .withTimestamp(LocalDateTime.now())
                .withEventType("Any")
                .withOrgId("testTenant")
                .withContext(
                        new Context.ContextBuilder()
                                .withAdditionalProperty("user_id", "123456-7890")
                                .withAdditionalProperty("user_name", "foobar")
                                .build()
                )
                .withEvents(List.of(
                        new Event.EventBuilder()
                                .withMetadata(new Metadata())
                                .withPayload(
                                        new Payload.PayloadBuilder()
                                                .withAdditionalProperty("k", "v")
                                                .withAdditionalProperty("k2", "v2")
                                                .withAdditionalProperty("k3", "v")
                                                .build()
                                ).build(),
                        new Event.EventBuilder()
                                .withMetadata(new Metadata())
                                .withPayload(
                                        new Payload.PayloadBuilder()
                                                .withAdditionalProperty("k", "b")
                                                .withAdditionalProperty("k2", "b2")
                                                .withAdditionalProperty("k3", "b")
                                                .build()
                                ).build()
                ))
                .build();

        final ActionOut targetActionOut = new ActionOut.ActionOutBuilder()
                .withId(targetAction.getId())
                .withVersion(targetAction.getVersion())
                .withBundle(targetAction.getBundle())
                .withApplication(targetAction.getApplication())
                .withTimestamp(targetAction.getTimestamp())
                .withEventType(targetAction.getEventType())
                .withOrgId(targetAction.getOrgId())
                .withContext(targetAction.getContext())
                .withEvents(targetAction.getEvents())
                .withSource(
                        new Source.SourceBuilder()
                                .withApplication(
                                        new Application.ApplicationBuilder()
                                                .withDisplayName("")
                                                .build()
                                )
                                .withBundle(
                                        new Bundle.BundleBuilder()
                                                .withDisplayName("bundle-display-name")
                                                .build()
                                )
                                .withEventType(
                                        new EventType.EventTypeBuilder()
                                                .withDisplayName("event-type-display-name")
                                                .build()
                                )
                                .build()
                )
                .build();

        final ParsingException exception = Assertions.assertThrows(
                ParsingException.class,
                () -> Parser.validate(targetActionOut),
                "exception expected, got none"
        );

        Assertions.assertEquals(1, exception.getValidationMessages().size(), "one validation exception expected");

        for (final var validationMessage : exception.getValidationMessages()) {
            Assertions.assertEquals("$.source.application.display_name: must be at least 1 characters long", validationMessage.getMessage(), "unexpected validation message");
        }
    }

    /**
     * Tests that a "property is missing but is required" validation error is
     * returned when an empty bundle object is present inside the source key in
     * an "action-out".
     */
    @Test
    void validParseableActionOutMissingBundle() {
        final UUID id = UUID.randomUUID();
        final Action targetAction = new Action.ActionBuilder()
                .withId(id)
                .withVersion("v1.1.0")
                .withBundle("my-bundle")
                .withApplication("Policies")
                .withTimestamp(LocalDateTime.now())
                .withEventType("Any")
                .withOrgId("testTenant")
                .withContext(
                        new Context.ContextBuilder()
                                .withAdditionalProperty("user_id", "123456-7890")
                                .withAdditionalProperty("user_name", "foobar")
                                .build()
                )
                .withEvents(List.of(
                        new Event.EventBuilder()
                                .withMetadata(new Metadata())
                                .withPayload(
                                        new Payload.PayloadBuilder()
                                                .withAdditionalProperty("k", "v")
                                                .withAdditionalProperty("k2", "v2")
                                                .withAdditionalProperty("k3", "v")
                                                .build()
                                ).build(),
                        new Event.EventBuilder()
                                .withMetadata(new Metadata())
                                .withPayload(
                                        new Payload.PayloadBuilder()
                                                .withAdditionalProperty("k", "b")
                                                .withAdditionalProperty("k2", "b2")
                                                .withAdditionalProperty("k3", "b")
                                                .build()
                                ).build()
                ))
                .build();

        final ActionOut targetActionOut = new ActionOut.ActionOutBuilder()
                .withId(targetAction.getId())
                .withVersion(targetAction.getVersion())
                .withBundle(targetAction.getBundle())
                .withApplication(targetAction.getApplication())
                .withTimestamp(targetAction.getTimestamp())
                .withEventType(targetAction.getEventType())
                .withOrgId(targetAction.getOrgId())
                .withContext(targetAction.getContext())
                .withEvents(targetAction.getEvents())
                .withSource(
                        new Source.SourceBuilder()
                                .withApplication(
                                        new Application.ApplicationBuilder()
                                                .withDisplayName("action-display-name")
                                                .build()
                                )
                                .withBundle(
                                        new Bundle.BundleBuilder()
                                                .build()
                                )
                                .withEventType(
                                        new EventType.EventTypeBuilder()
                                                .withDisplayName("event-type-display-name")
                                                .build()
                                )
                                .build()
                )
                .build();

        final ParsingException exception = Assertions.assertThrows(
                ParsingException.class,
                () -> Parser.validate(targetActionOut),
                "exception expected, got none"
        );

        Assertions.assertEquals(1, exception.getValidationMessages().size(), "one validation exception expected");

        for (final var validationMessage : exception.getValidationMessages()) {
            Assertions.assertEquals("$.source.bundle: required property 'display_name' not found", validationMessage.getMessage(), "unexpected validation message");
        }
    }

    /**
     * Tests that when an "action-out" which contains a source along with a
     * bundle with an empty display name gets validated, a "minimum length"
     * validation error is returned.
     */
    @Test
    void validParseableActionOutMissingBundleDisplayName() {
        final UUID id = UUID.randomUUID();
        final Action targetAction = new Action.ActionBuilder()
                .withId(id)
                .withVersion("v1.1.0")
                .withBundle("my-bundle")
                .withApplication("Policies")
                .withTimestamp(LocalDateTime.now())
                .withEventType("Any")
                .withOrgId("testTenant")
                .withContext(
                        new Context.ContextBuilder()
                                .withAdditionalProperty("user_id", "123456-7890")
                                .withAdditionalProperty("user_name", "foobar")
                                .build()
                )
                .withEvents(List.of(
                        new Event.EventBuilder()
                                .withMetadata(new Metadata())
                                .withPayload(
                                        new Payload.PayloadBuilder()
                                                .withAdditionalProperty("k", "v")
                                                .withAdditionalProperty("k2", "v2")
                                                .withAdditionalProperty("k3", "v")
                                                .build()
                                ).build(),
                        new Event.EventBuilder()
                                .withMetadata(new Metadata())
                                .withPayload(
                                        new Payload.PayloadBuilder()
                                                .withAdditionalProperty("k", "b")
                                                .withAdditionalProperty("k2", "b2")
                                                .withAdditionalProperty("k3", "b")
                                                .build()
                                ).build()
                ))
                .build();

        final ActionOut targetActionOut = new ActionOut.ActionOutBuilder()
                .withId(targetAction.getId())
                .withVersion(targetAction.getVersion())
                .withBundle(targetAction.getBundle())
                .withApplication(targetAction.getApplication())
                .withTimestamp(targetAction.getTimestamp())
                .withEventType(targetAction.getEventType())
                .withOrgId(targetAction.getOrgId())
                .withContext(targetAction.getContext())
                .withEvents(targetAction.getEvents())
                .withSource(
                        new Source.SourceBuilder()
                                .withApplication(
                                        new Application.ApplicationBuilder()
                                                .withDisplayName("action-display-name")
                                                .build()
                                )
                                .withBundle(
                                        new Bundle.BundleBuilder()
                                                .withDisplayName("")
                                                .build()
                                )
                                .withEventType(
                                        new EventType.EventTypeBuilder()
                                                .withDisplayName("event-type-display-name")
                                                .build()
                                )
                                .build()
                )
                .build();

        final ParsingException exception = Assertions.assertThrows(
                ParsingException.class,
                () -> Parser.validate(targetActionOut),
                "exception expected, got none"
        );

        Assertions.assertEquals(1, exception.getValidationMessages().size(), "one validation exception expected");

        for (final var validationMessage : exception.getValidationMessages()) {
            Assertions.assertEquals("$.source.bundle.display_name: must be at least 1 characters long", validationMessage.getMessage(), "unexpected validation message");
        }
    }

    /**
     * Tests that a "property is missing but is required" validation error is
     * returned when an empty event type object is present inside the source
     * key in an "action-out".
     */
    @Test
    void validParseableActionOutMissingEventType() {
        final UUID id = UUID.randomUUID();
        final Action targetAction = new Action.ActionBuilder()
                .withId(id)
                .withVersion("v1.1.0")
                .withBundle("my-bundle")
                .withApplication("Policies")
                .withTimestamp(LocalDateTime.now())
                .withEventType("Any")
                .withOrgId("testTenant")
                .withContext(
                        new Context.ContextBuilder()
                                .withAdditionalProperty("user_id", "123456-7890")
                                .withAdditionalProperty("user_name", "foobar")
                                .build()
                )
                .withEvents(List.of(
                        new Event.EventBuilder()
                                .withMetadata(new Metadata())
                                .withPayload(
                                        new Payload.PayloadBuilder()
                                                .withAdditionalProperty("k", "v")
                                                .withAdditionalProperty("k2", "v2")
                                                .withAdditionalProperty("k3", "v")
                                                .build()
                                ).build(),
                        new Event.EventBuilder()
                                .withMetadata(new Metadata())
                                .withPayload(
                                        new Payload.PayloadBuilder()
                                                .withAdditionalProperty("k", "b")
                                                .withAdditionalProperty("k2", "b2")
                                                .withAdditionalProperty("k3", "b")
                                                .build()
                                ).build()
                ))
                .build();

        final ActionOut targetActionOut = new ActionOut.ActionOutBuilder()
                .withId(targetAction.getId())
                .withVersion(targetAction.getVersion())
                .withBundle(targetAction.getBundle())
                .withApplication(targetAction.getApplication())
                .withTimestamp(targetAction.getTimestamp())
                .withEventType(targetAction.getEventType())
                .withOrgId(targetAction.getOrgId())
                .withContext(targetAction.getContext())
                .withEvents(targetAction.getEvents())
                .withSource(
                        new Source.SourceBuilder()
                                .withApplication(
                                        new Application.ApplicationBuilder()
                                                .withDisplayName("action-display-name")
                                                .build()
                                )
                                .withBundle(
                                        new Bundle.BundleBuilder()
                                                .withDisplayName("bundle-display-name")
                                                .build()
                                )
                                .withEventType(
                                        new EventType.EventTypeBuilder()
                                                .build()
                                )
                                .build()
                )
                .build();

        final ParsingException exception = Assertions.assertThrows(
                ParsingException.class,
                () -> Parser.validate(targetActionOut),
                "exception expected, got none"
        );

        Assertions.assertEquals(1, exception.getValidationMessages().size(), "one validation exception expected");

        for (final var validationMessage : exception.getValidationMessages()) {
            Assertions.assertEquals("$.source.event_type: required property 'display_name' not found", validationMessage.getMessage(), "unexpected validation message");
        }
    }

    /**
     * Tests that when an "action-out" which contains a source along with an
     * event type with an empty display name gets validated, a "minimum length"
     * validation error is returned.
     */
    @Test
    void validParseableActionOutMissingEventTypeDisplayName() {
        final UUID id = UUID.randomUUID();
        final Action targetAction = new Action.ActionBuilder()
                .withId(id)
                .withVersion("v1.1.0")
                .withBundle("my-bundle")
                .withApplication("Policies")
                .withTimestamp(LocalDateTime.now())
                .withEventType("Any")
                .withOrgId("testTenant")
                .withContext(
                        new Context.ContextBuilder()
                                .withAdditionalProperty("user_id", "123456-7890")
                                .withAdditionalProperty("user_name", "foobar")
                                .build()
                )
                .withEvents(List.of(
                        new Event.EventBuilder()
                                .withMetadata(new Metadata())
                                .withPayload(
                                        new Payload.PayloadBuilder()
                                                .withAdditionalProperty("k", "v")
                                                .withAdditionalProperty("k2", "v2")
                                                .withAdditionalProperty("k3", "v")
                                                .build()
                                ).build(),
                        new Event.EventBuilder()
                                .withMetadata(new Metadata())
                                .withPayload(
                                        new Payload.PayloadBuilder()
                                                .withAdditionalProperty("k", "b")
                                                .withAdditionalProperty("k2", "b2")
                                                .withAdditionalProperty("k3", "b")
                                                .build()
                                ).build()
                ))
                .build();

        final ActionOut targetActionOut = new ActionOut.ActionOutBuilder()
                .withId(targetAction.getId())
                .withVersion(targetAction.getVersion())
                .withBundle(targetAction.getBundle())
                .withApplication(targetAction.getApplication())
                .withTimestamp(targetAction.getTimestamp())
                .withEventType(targetAction.getEventType())
                .withOrgId(targetAction.getOrgId())
                .withContext(targetAction.getContext())
                .withEvents(targetAction.getEvents())
                .withSource(
                        new Source.SourceBuilder()
                                .withApplication(
                                        new Application.ApplicationBuilder()
                                                .withDisplayName("action-display-name")
                                                .build()
                                )
                                .withBundle(
                                        new Bundle.BundleBuilder()
                                                .withDisplayName("bundle-display-name")
                                                .build()
                                )
                                .withEventType(
                                        new EventType.EventTypeBuilder()
                                                .withDisplayName("")
                                                .build()
                                )
                                .build()
                )
                .build();

        final ParsingException exception = Assertions.assertThrows(
                ParsingException.class,
                () -> Parser.validate(targetActionOut),
                "exception expected, got none"
        );

        Assertions.assertEquals(1, exception.getValidationMessages().size(), "one validation exception expected");

        for (final var validationMessage : exception.getValidationMessages()) {
            Assertions.assertEquals("$.source.event_type.display_name: must be at least 1 characters long", validationMessage.getMessage(), "unexpected validation message");
        }
    }


    private Action getValidAction() {
        return new Action.ActionBuilder()
                .withAccountId("account-id")
                .withOrgId("my-org-id")
                .withSeverity("Important")
                .withBundle("my-bundle")
                .withApplication("my-app")
                .withEventType("my-event-type")
                .withTimestamp(LocalDateTime.now())
                .withContext(
                        new Context.ContextBuilder().withAdditionalProperty("foo", "bar").build()
                )
                .withRecipients(
                        List.of(
                                new Recipient.RecipientBuilder().build()
                        )
                )
                .withEvents(
                        List.of(
                                new Event.EventBuilder()
                                        .withMetadata(new Metadata.MetadataBuilder().build())
                                        .withPayload(new Payload.PayloadBuilder()
                                                .withAdditionalProperty("foo", "bar")
                                                .build())
                                        .build()
                        )
                )
                .build();
    }

    private void testParserEncode(Action action, boolean fails) {
        Executable encoding = () -> Parser.encode(action);
        if (fails) {
            assertThrows(ParsingException.class, encoding);
        } else {
            assertDoesNotThrow(encoding);
        }
    }

    private void testDate(String stringAsDate, LocalDateTime dateTime) {
        String serialized = String.format(
                "{\"bundle\":\"my-bundle\",\"application\":\"Policies\",\"event_type\":\"Any\",\"timestamp\":\"%s\",\"org_id\":\"testTenant\",\"context\":{},\"events\":[]}\n",
                stringAsDate
        );
        assertEquals(
                dateTime,
                Parser.decode(serialized).getTimestamp()
        );
    }

    private Optional<Integer> getInteger(String string) {
        try {
            return Optional.of(Integer.parseInt(string));
        } catch (NumberFormatException nfe) {
            return Optional.empty();
        }
    }

    private boolean hasField(JsonNode node, String field) {
        Optional<Integer> numericField = getInteger(field);
        if (numericField.isPresent()) {
            return node.has(numericField.get());
        }

        return node.has(field);
    }

    private JsonNode getField(JsonNode node, String field) {
        Optional<Integer> numericField = getInteger(field);
        if (numericField.isPresent()) {
            return node.get(numericField.get());
        }

        return node.get(field);
    }

    private void testEncodingAndDecoding(Action action, boolean shouldFail) throws JsonProcessingException {
        Executable encoding = () -> Parser.encode(action);

        if (shouldFail) {
            assertThrows(ParsingException.class, encoding);
        } else {
            assertDoesNotThrow(encoding);
        }

        String encodedAction = Parser.objectMapper.writeValueAsString(action);

        Executable decoding = () -> Parser.decode(encodedAction);
        if (shouldFail) {
            assertThrows(ParsingException.class, decoding);
        } else {
            assertDoesNotThrow(decoding);
        }
    }

    /**
     * This method removes a field from a valid template and checks one of these two cases:
     - if {@code isRequired} is true, the field removal should trigger an exception throw when the template is decoded
     - otherwise, the field removal should not cause any exception during the decoding as the field is expected to be optional
     */
    private void testRequiredField(String field, boolean isRequired, String template) throws JsonProcessingException {
        JsonNode base = objectMapper.readTree(template);
        String[] steps = field.split("\\.");

        JsonNode node = base;
        for (int i = 0; i < steps.length; i++) {
            String step = steps[i];

            if (!hasField(node, step)) {
                throw new RuntimeException("Field " + field + " does not exist in the template - unable to remove it. Current step " + step);
            }

            if (i == steps.length - 1) {
                ((ObjectNode)node).remove(step);
            } else {
                node = getField(node, step);
            }
        }

        String serialized = objectMapper.writeValueAsString(base);

        Executable parsing = () -> Parser.decode(serialized);

        if (isRequired) {
            assertThrows(ParsingException.class, parsing);
        } else {
            assertDoesNotThrow(parsing);
        }

    }

}

package com.autotestfix.samples.nullbug;

import org.junit.jupiter.api.Test;
import java.util.HashMap;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class UserLookupTest {

    @Test
    void returnsNameForKnownUser() {
        Map<String, User> users = new HashMap<>();
        users.put("u1", new User("Asha"));
        UserLookup lookup = new UserLookup();
        assertEquals("Asha", lookup.getUserName(users, "u1"));
    }

    @Test
    void missingUserReturnsUnknownInsteadOfCrashing() {
        Map<String, User> users = new HashMap<>();
        UserLookup lookup = new UserLookup();
        assertEquals("unknown", lookup.getUserName(users, "missing"));
    }
}

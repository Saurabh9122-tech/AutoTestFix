package com.autotestfix.samples.nullbug;

import java.util.Map;

public class UserLookup {
    // BUG: no null check. users.get(id) returns null for an unknown id,
    // and .getName() on null throws NullPointerException.
    public String getUserName(Map<String, User> users, String id) {
        return users.get(id).getName();
    }
}

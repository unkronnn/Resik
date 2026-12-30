package com.resik.api.repository;

import com.resik.api.entity.User;

class KunciUserImpl extends KunciBarisImpl<User> implements KunciUser {
    KunciUserImpl() { super(User.class); }
}

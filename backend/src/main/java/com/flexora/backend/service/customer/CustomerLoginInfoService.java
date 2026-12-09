package com.flexora.backend.service.customer;

import com.flexora.backend.entity.CustomerLoginInfo;

public interface CustomerLoginInfoService {
    public CustomerLoginInfo findById(int id);

    public CustomerLoginInfo findByEmail(String email);

    public CustomerLoginInfo findByToken(String token);

    public CustomerLoginInfo save(CustomerLoginInfo customerLoginInfo);

    public void delete(CustomerLoginInfo customerLoginInfo);
}

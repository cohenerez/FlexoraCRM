package com.flexora.backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.flexora.backend.entity.CustomerLoginInfo;

public interface CustomerLoginInfoRepository extends JpaRepository<CustomerLoginInfo, Integer> {
    public CustomerLoginInfo findById(int id);

    public CustomerLoginInfo findByToken(String token);

    public CustomerLoginInfo findByUsername(String email);
}

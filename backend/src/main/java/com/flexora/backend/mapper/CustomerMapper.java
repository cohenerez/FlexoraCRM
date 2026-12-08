package com.flexora.backend.mapper;

import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

import com.flexora.backend.dto.CustomerDTO;
import com.flexora.backend.model.Customer;



@Mapper(componentModel = "spring")
public interface CustomerMapper {
      CustomerDTO toDto(Customer customer);
    Customer toEntity(CustomerDTO customerDTO);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
       void updateCustomerFromDto(@MappingTarget Customer entity, CustomerDTO dto);

}
package com.examsphere.common.service;

import com.examsphere.common.dto.PagedResponse;
import org.springframework.data.domain.Pageable;

/**
 * Generic service contract illustrating Java Generics and Abstraction across domain services.
 */
public interface BaseService<D, ID> {

    D findById(ID id);

    PagedResponse<D> findAll(Pageable pageable);

    void deleteById(ID id);
}

package com.seamline.manufacturers;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

/**
 * Spring Data generates the implementation at startup. JpaSpecificationExecutor adds
 * findAll(Specification, Pageable), which the search endpoint uses in Step C.
 */
interface ManufacturerRepository
        extends JpaRepository<Manufacturer, Long>, JpaSpecificationExecutor<Manufacturer> {
}

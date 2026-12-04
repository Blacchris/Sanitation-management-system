package com.sanitation.management.service_request.entity;

import jakarta.persistence.*;
import lombok.Getter;

@Entity
@Table(
        name = "ghana_districts",
        uniqueConstraints = {
                @UniqueConstraint(columnNames = {"name", "region_id"})
        }
)
@Getter
public class GhanaDistrict {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "region_id", nullable = false)
    private GhanaRegion region;
}
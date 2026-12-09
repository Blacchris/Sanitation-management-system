package com.sanitation.management.service_request.entity;

import jakarta.persistence.*;
import lombok.Getter;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "ghana_regions")
@Getter
public class GhanaRegion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String name;

    @OneToMany(mappedBy = "region")
    private List<GhanaDistrict> districts = new ArrayList<>();
}
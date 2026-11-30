package com.example.backend.repository;

import com.example.backend.model.ConfiguracionSistema;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ConfiguracionRepository extends JpaRepository<ConfiguracionSistema, Integer> {
    Optional<ConfiguracionSistema> findByClave(String clave);
}
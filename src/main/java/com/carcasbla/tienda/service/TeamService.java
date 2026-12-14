package com.carcasbla.tienda.service;

import com.carcasbla.tienda.model.Team;
import com.carcasbla.tienda.repository.TeamRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class TeamService {

    private final TeamRepository repository;

    public TeamService(TeamRepository repository) {
        this.repository = repository;
    }

    public List<Team> getTeam() {
        return repository.findAllByOrderByIdAsc();
    }
}

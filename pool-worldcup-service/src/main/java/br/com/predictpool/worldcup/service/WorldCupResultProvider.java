package br.com.predictpool.worldcup.service;

import java.util.List;

import br.com.predictpool.worldcup.domain.Match;

public interface WorldCupResultProvider {

    List<Match> fetchMatches();
}

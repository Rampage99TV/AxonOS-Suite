package it.axonos.stages.client;


public interface StageClientListener {

    void onStagesChanged();

    void onStageResult(boolean success, String stageId, String message);
}

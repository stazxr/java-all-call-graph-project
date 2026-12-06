package demo.lineage.service.tdmq;

public abstract class AbstractConsumer<DTO> {
    public abstract CopeResult onMessage(TopicMessage message);
}

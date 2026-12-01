package com.jiaxian.analytics.management;

import com.jiaxian.analytics.domain.Channel;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import static com.jiaxian.analytics.management.ManagementSettingsRepository.*;

@Service
public class ManagementSettingsService {
    private final ManagementSettingsRepository repository;
    public ManagementSettingsService(ManagementSettingsRepository repository) { this.repository=repository; }
    public record Settings(List<Owner> channels, List<String> departments, List<Target> targets) {}
    public Settings settings() {
        var channels=repository.channels();
        return new Settings(channels,channels.stream().map(Owner::department).filter(java.util.Objects::nonNull).distinct().sorted().toList(),repository.targets());
    }
    @Transactional
    public void saveOwner(long id,String department) {
        requireChannel(id);
        if(department!=null && department.length()>100) throw new IllegalArgumentException("部门名称最多 100 字");
        repository.lockChannel(id);
        repository.saveOwner(id,department);
    }
    @Transactional
    public void saveTarget(Target target) {
        if(target==null || target.period()==null || target.periodStart()==null || !Double.isFinite(target.targetValue()) || target.targetValue()<=0)
            throw new IllegalArgumentException("目标必须为正数，日期不能为空");
        ManagementPeriod.resolve(target.period(),target.periodStart(),target.periodStart());
        if("OVERALL".equals(target.scopeType())) {
            if(target.scopeId()!=0 || !"PV".equals(target.metric())) throw new IllegalArgumentException("全站仅支持 PV 目标");
        } else if("CHANNEL".equals(target.scopeType())) {
            var channel=requireChannel(target.scopeId());
            String metric=Channel.isCompositeCategory(channel.category())?"CTR":"PV";
            if(!metric.equals(target.metric()) || ("CTR".equals(metric)&&target.targetValue()>1))
                throw new IllegalArgumentException("频道指标或点击率目标不合法");
        } else throw new IllegalArgumentException("不支持的目标范围");
        repository.saveTarget(target);
    }
    private Owner requireChannel(long id) {
        return repository.channels().stream().filter(c->c.channelId()==id).findFirst()
            .orElseThrow(()->new IllegalArgumentException("频道不存在"));
    }
}

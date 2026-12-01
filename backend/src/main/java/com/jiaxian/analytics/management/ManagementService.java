package com.jiaxian.analytics.management;

import com.jiaxian.analytics.channel.*;
import com.jiaxian.analytics.domain.Channel;
import org.springframework.stereotype.Service;
import java.time.LocalDate;
import java.util.*;
import static com.jiaxian.analytics.management.ManagementReport.*;

@Service
public class ManagementService {
    private final ManagementQueryRepository queries;
    private final ManagementSettingsRepository settings;
    private final ChannelCockpitService channels;
    public ManagementService(ManagementQueryRepository queries,ManagementSettingsRepository settings,ChannelCockpitService channels) {
        this.queries=queries;this.settings=settings;this.channels=channels;
    }
    @org.springframework.transaction.annotation.Transactional(readOnly=true, isolation=org.springframework.transaction.annotation.Isolation.REPEATABLE_READ)
    public ManagementReport report(String period,LocalDate start,String department) {
        department=department==null || department.isBlank()?null:department.trim();
        var coverage=queries.coverage();
        LocalDate dataAsOf=coverage.last();
        // Empty datasets still render a usable period picker; the report's availability remains false.
        var range=ManagementPeriod.resolve(period,start,dataAsOf==null?LocalDate.now(java.time.ZoneId.of("Asia/Shanghai")):dataAsOf);
        LocalDate end=dataAsOf==null?range.to():(range.to().isAfter(dataAsOf)?dataAsOf:range.to());
        boolean available=coverage.covers(range.from(),range.to());
        boolean prevAvailable=coverage.covers(range.previousFrom(),range.previousTo());
        var current=queries.figures(range.from(),end,department);
        var previous=queries.figures(range.previousFrom(),range.previousTo(),department);
        List<Metric> metrics=new ArrayList<>();
        add(metrics,"pv","全站 PV",(double)current.pv(),(double)previous.pv(),range.from(),range.to(),available,prevAvailable);
        add(metrics,"uv","阅读 UV",(double)current.uv(),(double)previous.uv(),range.from(),range.to(),available,prevAvailable);
        add(metrics,"depth","人均浏览",ratio(current.pv(),current.uv()),ratio(previous.pv(),previous.uv()),range.from(),range.to(),available,prevAvailable);
        add(metrics,"interaction","互动率",ratio(current.interactions(),current.pv()),ratio(previous.interactions(),previous.pv()),range.from(),range.to(),available,prevAvailable);
        add(metrics,"creators","近90天活跃创作者",(double)current.creators(),(double)previous.creators(),end.minusDays(89),end,
            available&&coverage.covers(end.minusDays(89),end),prevAvailable&&coverage.covers(range.previousTo().minusDays(89),range.previousTo()));
        add(metrics,"commenters","评论参与人数",(double)current.commenters(),(double)previous.commenters(),range.from(),range.to(),available,prevAvailable);
        List<Trend> trend=new ArrayList<>();
        LocalDate bucket=range.from();
        for(int i=0;i<5;i++) bucket=ManagementPeriod.previous(range.period(),bucket);
        for(int i=0;i<6;i++) {
            var r=ManagementPeriod.resolve(range.period(),bucket,dataAsOf==null?range.to():dataAsOf);
            var f=queries.figures(r.from(),r.to(),department);
            Double year=coverage.covers(r.yearAgoFrom(),r.yearAgoTo())?(double)queries.figures(r.yearAgoFrom(),r.yearAgoTo(),department).pv():null;
            boolean full=coverage.covers(r.from(),r.to());
            trend.add(new Trend(r.from(),r.to(),full?(double)f.pv():null,year,
                full&&coverage.covers(r.to().minusDays(89),r.to())?(double)f.creators():null,full?(double)f.commenters():null,
                full?(double)f.uv():null,full?ratio(f.pv(),f.uv()):null,full?ratio(f.interactions(),f.pv()):null));
            bucket=ManagementPeriod.next(range.period(),bucket);
        }
        var now=channels.snapshot(range.from(),end);
        Map<Long,ChannelPeriod> before=new HashMap<>();
        channels.snapshot(range.previousFrom(),range.previousTo()).forEach(c->before.put(c.id(),c.period()));
        var domains=now.stream().filter(c->!Channel.isCompositeCategory(c.category())).map(ChannelCockpitService.ChannelSnapshot::period).toList();
        var composites=now.stream().filter(c->Channel.isCompositeCategory(c.category())).map(ChannelCockpitService.ChannelSnapshot::period).toList();
        var domainMedian=Medians.domain(domains);
        var compositeMedian=Medians.composite(composites,(int)domains.stream().filter(c->c.content().pv()>0).count());
        var owners=settings.owners();
        var targets=settings.targets().stream().filter(t->t.period().equals(range.period())&&t.periodStart().equals(range.from())).toList();
        List<ManagedChannel> rows=new ArrayList<>();
        List<Contribution> contributions=new ArrayList<>();
        for(var c:now) {
            if(department!=null&&!department.equals(owners.get(c.id()))) continue;
            boolean composite=Channel.isCompositeCategory(c.category());
            var prev=available&&prevAvailable?before.get(c.id()):null;
            var diagnoses=composite?ChannelDiagnoser.diagnoseComposite(c.period(),prev,compositeMedian)
                :ChannelDiagnoser.diagnoseDomain(c.period(),prev,domainMedian);
            Double target=targets.stream().filter(t->t.scopeType().equals("CHANNEL")&&t.scopeId()==c.id()).map(ManagementSettingsRepository.Target::targetValue).findFirst().orElse(null);
            rows.add(new ManagedChannel(new ChannelRow(c.id(),c.name(),c.category(),c.period(),prev,diagnoses),owners.get(c.id()),
                composite?compositeMedian.get(Medians.CTR):domainMedian.get(Medians.OWN_ENTRY_SHARE),target));
            if(!composite) {
                long pv=c.period().content().pv();
                Long prevPv=prev==null?null:prev.content().pv();
                contributions.add(new Contribution(c.id(),c.name(),pv,prevPv,prevPv==null?null:pv-prevPv));
            }
        }
        long remainder=current.pv()-contributions.stream().mapToLong(Contribution::current).sum();
        long oldRemainder=previous.pv()-contributions.stream().filter(c->c.previous()!=null).mapToLong(Contribution::previous).sum();
        boolean comparable=available&&prevAvailable;
        if(remainder!=0 || (comparable&&oldRemainder!=0))
            contributions.add(new Contribution(0,"未归属",remainder,comparable?oldRemainder:null,comparable?remainder-oldRemainder:null));
        return new ManagementReport(dataAsOf,coverage.first(),range,department,department==null?"全站":"负责部门 · "+department,
            available,metrics,trend,rows,contributions,queries.experts(end),queries.discussions(range.from(),end,department),targets);
    }
    static Double ratio(long numerator,long denominator) { return denominator==0?null:numerator/(double)denominator; }
    static void add(List<Metric> list,String key,String label,Double value,Double previous,LocalDate from,LocalDate to,boolean available,boolean prior) {
        Double v=available?value:null,p=prior?previous:null;
        Double delta=v==null||p==null?null:v-p;
        list.add(new Metric(key,label,v,p,delta,delta==null||p==0?null:delta/Math.abs(p),from,to,available?"COMPLETE":"INCOMPLETE"));
    }
}

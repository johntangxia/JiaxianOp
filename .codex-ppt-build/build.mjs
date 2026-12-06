import fs from 'node:fs/promises';
import path from 'node:path';
import { Presentation, PresentationFile } from '@oai/artifact-tool';

const ROOT = '/Users/redschapira/JiaxianOp';
const BUILD = path.join(ROOT, '.codex-ppt-build');
const ASSET = path.join(BUILD, 'assets');
const RENDER = path.join(BUILD, 'rendered');
const DRAFT = path.join(BUILD, 'draft.pptx');
const FONT = 'PingFang SC';
const C = {
  paper: '#F7F3ED', white: '#FFFEFC', ink: '#202B3A', muted: '#617083',
  orange: '#B85C3E', orangeDark: '#83432F', blush: '#F2E4D9', pale: '#FBF8F4',
  line: '#DDD6CF', gray: '#8B9299', green: '#547763', cream: '#EFE6DA', navy: '#253249',
};
const P = Presentation.create({ slideSize: { width: 1280, height: 720 } });

function box(slide, name, x, y, w, h, fill='none', lineFill='none', lineWidth=0) {
  return slide.shapes.add({geometry:'rect', name, position:{left:x,top:y,width:w,height:h}, fill,
    line:{style:'solid',fill:lineFill,width:lineWidth}});
}
function text(slide, name, str, x, y, w, h, size=24, color=C.ink, bold=false, align='left') {
  const sh = slide.shapes.add({geometry:'textbox',name,position:{left:x,top:y,width:w,height:h},fill:'none',line:{style:'solid',fill:'none',width:0}});
  sh.text = String(str);
  sh.text.style = {typeface:FONT,fontSize:size,color,bold,alignment:align,verticalAlignment:'top',wrap:'square',autoFit:'none',insets:{top:0,right:0,bottom:0,left:0}};
  return sh;
}
function line(slide,x,y,w,color=C.line,h=1){ box(slide,`rule-${x}-${y}`,x,y,w,h,color); }
async function image(slide, name, file, x,y,w,h, alt) {
  const bytes = await fs.readFile(path.join(ASSET,file));
  slide.images.add({blob:new Uint8Array(bytes),contentType:'image/png',alt,fit:'contain',position:{left:x,top:y,width:w,height:h}});
}
function notes(slide, pages, extra='') {
  slide.speakerNotes.text = `來源：稼先社区运营分析平台《设计理念与应用指南》PDF，第 ${pages} 页。原项目为模拟与验证参考环境；页面截图和案例数据为模拟或虚构数据。${extra ? `\n${extra}` : ''}`;
}
function header(title, subtitle, page, section='运营分析平台') {
  const s=P.slides.add(); s.background.fill=C.white;
  text(s,'section-label',section.toUpperCase(),70,34,900,24,16,C.orange,true);
  text(s,'page-number',String(page).padStart(2,'0'),1160,34,50,24,16,C.gray,true,'right');
  text(s,'slide-title',title,70,68,1140,58,42,C.ink,true);
  if(subtitle) text(s,'slide-subtitle',subtitle,72,128,1120,34,22,C.muted,false);
  line(s,70,170,1140,C.line,1);
  text(s,'footer','稼先社区  /  运营分析平台',70,684,800,20,14,C.gray,false);
  text(s,'footer-page',String(page),1170,684,40,20,14,C.gray,false,'right');
  return s;
}
function columns(s, blocks, y=208, h=400, gap=28, cols=blocks.length) {
  const total=1140, w=(total-gap*(cols-1))/cols;
  blocks.forEach((b,i)=>{
    const x=70+i*(w+gap);
    text(s,`col-title-${i}`,b.title,x,y,w,42,b.titleSize||28,b.titleColor||C.orange,true);
    if(b.kicker) text(s,`col-kicker-${i}`,b.kicker,x,y+53,w,32,19,C.gray,true);
    text(s,`col-body-${i}`,b.body,x,y+(b.kicker?94:54),w,h-(b.kicker?94:54),b.size||25,b.color||C.ink,false);
    if(i>0) box(s,`col-divider-${i}`,x-gap/2,y+2,1,h-12,C.line);
  });
}
function screenshotSlide(title, subtitle, page, asset, callouts, sourcePage, imgBox={x:70,y:205,w:790,h:306}) {
  const s=header(title,subtitle,page);
  image(s,'dashboard-screenshot',asset,imgBox.x,imgBox.y,imgBox.w,imgBox.h,`${title}界面截图，模拟数据`);
  const x=imgBox.x+imgBox.w+38, w=1140-(x-70);
  let y=208;
  callouts.forEach((c,i)=>{
    text(s,`callout-label-${i}`,c.title,x,y,w,32,22,C.orange,true);
    text(s,`callout-body-${i}`,c.body,x,y+39,w,c.h||86,c.size||22,C.ink,false);
    y += (c.h||86)+74;
    if(i<callouts.length-1) line(s,x,y-28,w,C.line,1);
  });
  notes(s,sourcePage);
  return s;
}
function metric(s, label, value, x, y, w, color=C.orange) {
  text(s,`metric-label-${label}`,label,x,y,w,28,20,C.muted,true);
  text(s,`metric-value-${label}`,value,x,y+35,w,76,56,color,true);
}

// 01 Cover — a quiet editorial composition, with title and key purpose kept large.
{
  const s=P.slides.add(); s.background.fill=C.paper;
  box(s,'cover-accent',0,0,22,720,C.orange);
  text(s,'cover-kicker','稼先社区  /  运营分析平台',78,74,940,30,20,C.orange,true);
  line(s,78,122,240,C.orange,3);
  text(s,'cover-title','让优质内容\n被更多人看见',78,180,835,190,58,C.ink,true);
  text(s,'cover-subtitle','设计理念与运营应用指南',82,415,810,54,32,C.orangeDark,true);
  text(s,'cover-description','以全站 PV 为目标，连接频道、账号、人员与内容分析，\n让团队看见差距、找到线索，激发专家讨论与交流。',82,488,950,90,25,C.muted,false);
  text(s,'cover-meta','管理者与社区运营人员参考  ·  2026 年 10 月',82,644,1000,28,18,C.gray,false);
  box(s,'cover-mark',1015,186,180,390,C.blush);
  text(s,'cover-mark-word','PV',1038,270,138,82,58,C.orange,true,'center');
  line(s,1057,376,98,C.orange,3);
  text(s,'cover-mark-caption','看见差距\n找到机会\n验证行动',1032,407,150,120,25,C.ink,true,'center');
  notes(s,'1');
}

// 02 Reading guide
{
  const s=header('阅读指南','按职责进入相关页面，先统一目标与指标口径。',2);
  columns(s,[
    {title:'管理者',body:'了解全站目标、部门协作方式与可观察的结果。\n\n优先阅读：平台目标、增长机制、案例与落地边界。'},
    {title:'频道负责人',body:'比较同类对象，找出入口分发、内容供给和互动表现的差距。\n\n优先阅读：频道驾驶舱、竞赛榜、对比与下钻。'},
    {title:'网站运营',body:'跨频道观察用户、创作者、内容和运营任务，提出可以验证的改进动作。\n\n优先阅读：读者、创作者、用户与增长闭环。'},
  ],220,390,28,3);
  line(s,70,625,1140,C.orange,2);
  text(s,'principles','使用原则：结果与过程一起看；同类晾晒用于发现和讨论；先设置基线再复盘；所有截图与案例均为模拟数据。',70,642,1140,32,19,C.muted,false);
  notes(s,'2');
}

// 03 Purpose and goal
{
  const s=header('平台要共同回答的两个问题','目标不只是增加一次点击，而是让浏览与专业交流持续发生。',3);
  metric(s,'直接目标','提升全站 PV',82,228,500,C.orange);
  text(s,'pv-explain','PV 是浏览次数，不是人数。通过优质内容供给、清晰的分发入口和站内继续探索，增加有价值内容的浏览。',82,350,490,140,25,C.ink);
  box(s,'center-rule',636,220,1,370,C.line);
  metric(s,'长期目标','激发专家讨论',695,228,500,C.navy);
  text(s,'discussion-explain','把点赞、评论、分享、回访和持续创作放在一起观察，让专业观点更容易碰撞，也让专家愿意持续贡献。',695,350,495,140,25,C.ink);
  line(s,82,568,1108,C.line,1);
  text(s,'goal-caveat','从差距到改进：在合理范围内比较，再沿频道、账号、人员与内容下钻，最后用运营行动验证假设。',82,591,1110,54,23,C.orangeDark,true);
  notes(s,'3');
}

// 04 Content-to-conversation loop
{
  const s=header('从内容到持续贡献','PV 增长依赖内容被发现、被阅读，并引发下一次参与。',4);
  const steps=[['01','内容供给','专家分享文章与视频'],['02','入口分发','综合与领域入口让内容被发现'],['03','浏览消费','用户点击、阅读并继续探索'],['04','讨论交流','点赞、评论、分享与观点碰撞'],['05','再次贡献','反馈促成持续创作']];
  const x0=70,w=207,gap=24;
  steps.forEach((st,i)=>{
    const x=x0+i*(w+gap);
    text(s,`loop-num-${i}`,st[0],x,240,w,42,26,C.orange,true);
    line(s,x,294,w,C.orange,2);
    text(s,`loop-title-${i}`,st[1],x,320,w,52,28,C.ink,true);
    text(s,`loop-body-${i}`,st[2],x,388,w,118,22,C.muted,false);
    if(i<steps.length-1) text(s,`loop-arrow-${i}`,'›',x+w+4,330,22,42,32,C.orange,true,'center');
  });
  text(s,'loop-bottom','每一环都可观测：浏览规模、曝光点击、互动反馈、读者留存与创作者供给。',70,566,1140,42,23,C.orangeDark,true);
  notes(s,'3');
}

// 05 Operating cycle
{
  const s=header('从晾晒到复盘','看板提供一套反复使用的运营方法，而不是一个最终排名。',5);
  const items=[
    ['01  晾晒','全站、频道和同类对象并排看；比较时同时展示比例与绝对量。'],
    ['02  定位','分解来源、频道、账号、作者，以及文章和视频。'],
    ['03  理解','结合读者、专家、互动和内容供给，解释差异。'],
    ['04  行动','把假设转成选题、推荐、活动或作者支持计划。'],
    ['05  复盘','记录基线、目标与观察窗口，再讨论变化是否持续。'],
  ];
  items.forEach((it,i)=>{
    const y=212+i*82;
    text(s,`cycle-label-${i}`,it[0],78,y,228,40,25,C.orange,true);
    text(s,`cycle-body-${i}`,it[1],326,y,846,56,24,C.ink,false);
    if(i<items.length-1) line(s,78,y+62,1092,C.line,1);
  });
  notes(s,'4');
}

// 06-08 platform core
screenshotSlide('总览看板','先看全站结果，再决定需要进入哪个分析维度。',6,'overview-1.png',[
  {title:'先核对范围',body:'确认日期、对象与筛选条件。',h:54},
  {title:'观察结果',body:'看 PV 规模、趋势和周期变化，定位变化明显的时段。',h:80},
  {title:'向下查证',body:'从总量进入频道、账号、作者与内容，避免只在汇总数上猜原因。',h:90},
],5);
screenshotSlide('访问流向','首页先看入口与站内去向的汇总；选中节点后在同一流向图内继续展开。',7,'visitflow-1.png',[
  {title:'入口来源',body:'识别主动打开、群转发、应用号、公众号、W3、心声和其他网站等来源。',h:104},
  {title:'站内行为',body:'追踪访问进入后去了哪些频道、页面与互动位置。',h:80},
  {title:'数据边界',body:'当前流向为合成演示；接入真实来源标记、会话和事件顺序后，才能作真实路径判断。',h:104,size:20},
],6);
{
  const s=header('综合频道与领域频道','面向同一个 PV 目标，承担不同的运营职责。',8);
  columns(s,[
    {title:'综合频道｜入口分发',kicker:'让内容获得展示机会',body:'关注、推荐、热点、视频、直播等入口。\n\n观察曝光、点击、点击率和触达，并查看点击内容的领域分布。\n\n核心问题：哪些内容获得了展示，哪些被用户选择？',size:23},
    {title:'领域频道｜内容与来源',kicker:'让专业内容持续供给',body:'观察所属内容在各来源的 PV、互动与供给，也看自主分发、作者、账号和具体内容。\n\n核心问题：领域内容从哪里获得浏览，供给与反馈是否匹配？',size:23},
  ],220,370,62,2);
  line(s,70,625,1140,C.orange,2);
  text(s,'channel-collaboration','协作关键：入口曝光按展示位置统计；领域内容 PV 按内容归属统计，两者不能当作同一指标。',70,642,1140,32,20,C.orangeDark,true);
  notes(s,'7');
}

// 09-12 channel analysis
screenshotSlide('频道驾驶舱','把分发、内容来源与互动放在同一视图，先找到变化再看详情。',9,'channel-1.png',[
  {title:'综合入口',body:'看曝光和点击绝对量，再结合点击率、触达与领域覆盖。',h:80},
  {title:'领域内容',body:'看 PV、来源、自主分发、互动、内容供给，理解流量结构。',h:82},
  {title:'深入频道',body:'通过账号和内容列表找到主要贡献者，再核实内容和受众反馈。',h:80},
],8);
screenshotSlide('频道竞赛榜','同类比较帮助发现差距，适合用来提出问题和交流做法。',10,'leaderboard-1.png',[
  {title:'发现',body:'比较排名、名次变化及各维度表现，确定值得关注的频道。',h:78},
  {title:'核实',body:'榜内健康分是相对结果；结合实际规模、周期和指标口径判断。',h:86},
  {title:'讨论',body:'请表现突出的团队分享入口策略、选题节奏和内容经验。',h:78},
],9);
screenshotSlide('对比分析','选择 2–5 个同类型对象，把差异放在同一张表中。',11,'compare-1.png',[
  {title:'先统一范围',body:'核对对象类型、日期和指标统计口径。',h:58},
  {title:'再找差异',body:'同步看 PV、UV、互动率、来源占比与内容供给。',h:72},
  {title:'读懂标记',body:'绿色表示当前规则下较优；不是绝对评价，也不代表因果。',h:82},
],10);
{
  const s=header('从频道下钻到内容','先拆来源，再找贡献对象，最后形成可验证的行动假设。',12);
  const blocks=[
    {title:'频道',body:'PV 变化来自综合入口、自主入口、搜索、分享，还是其他来源？\n\n同时看数量与占比。'},
    {title:'账号与作者',body:'哪些账号、作者或单篇内容带来主要变化？\n\n合著内容在作者视角可能重复归属。'},
    {title:'内容',body:'结合文章或视频的曝光、点击、停留与互动，了解用户是否继续消费。'},
    {title:'行动',body:'对内容供给、入口呈现和作者支持分别设计动作，并设定复盘窗口。'},
  ];
  blocks.forEach((b,i)=>{
    const x=70+(i%2)*590,y=218+Math.floor(i/2)*200;
    text(s,`drill-title-${i}`,b.title,x,y,520,38,28,C.orange,true);
    text(s,`drill-body-${i}`,b.body,x,y+50,520,128,24,C.ink,false);
    if(i%2===1) line(s,70,y+176,1140,C.line,1);
  });
  notes(s,'11');
}

// 13-15 reader/creator/member
screenshotSlide('读者分析','活跃、留存、激活漏斗和读者分层共同补充 PV。',13,'readers-1.png',[
  {title:'留存同期群',body:'按加入周或月分组，横向看同批成员后续是否活跃。',h:74},
  {title:'激活漏斗',body:'浏览、互动、发帖及第二周活跃分别以加入人数为分母；步骤是独立统计。',h:96,size:21},
  {title:'解读边界',body:'检查周期完整性和样本量；小群体的比例容易波动。',h:76},
],12);
screenshotSlide('创作者分析','从读者到创作者，观察贡献结构、成长速度和集中风险。',14,'creators-1.png',[
  {title:'看结构',body:'识别读者、互动者、创作者和活跃创作者的规模。',h:68},
  {title:'看培养',body:'结合到达率、耗时和创作者留存，找到从阅读走向创作的机会。',h:80},
  {title:'看集中',body:'头部份额和基尼系数提示内容供给是否依赖少数作者；需要结合具体内容判断。',h:96,size:21},
],13);
screenshotSlide('用户分析','把生命周期、价值层次和兴趣线索放在一起理解。',15,'users-1.png',[
  {title:'生命周期',body:'观察新成员、活跃、回流、沉默等状态及其变化。',h:68},
  {title:'流转矩阵',body:'行是 30 天前的阶段，列是现在；单元格比例以该行人数为分母。',h:86},
  {title:'读转移',body:'重点关注沉默→活跃/回流（唤回）和活跃→沉默（流失风险），再结合成员行为核实。',h:100,size:21},
],14);

// 16-23 RFM
{
  const s=header('RFM：按行为差异安排运营','用户分析和 KOL 管理都使用 RFM，但统计对象与 F、M 口径不同。',16,'RFM 专题');
  const defs=[['R｜最近','最近一次行为距统计日多近？','越近，R 通常越高'],['F｜频次','统一时间窗内发生了多少次？','区分偶尔参与与持续参与'],['M｜贡献','时间窗内累计贡献多少？','可用金额、积分或加权参与分']];
  defs.forEach((d,i)=>{
    const x=82+i*386;
    text(s,`rfm-letter-${i}`,d[0],x,235,340,52,36,C.orange,true);
    line(s,x,296,340,C.orange,2);
    text(s,`rfm-question-${i}`,d[1],x,326,340,84,25,C.ink,true);
    text(s,`rfm-hint-${i}`,d[2],x,427,340,72,23,C.muted,false);
  });
  line(s,82,550,1116,C.line,1);
  text(s,'rfm-warning','相对分层是分析工具，不是对人的价值判断；低分或预警只是信号，不是原因。',82,576,1116,64,24,C.orangeDark,true);
  notes(s,'15');
}
{
  const s=header('RFM 的行业常见做法','把历史行为转成可解释的人群，再为不同人群安排不同动作。',17,'RFM 专题');
  const steps=[['01','定范围','对象、统计日、行为类型和时间窗'],['02','算三维','最近时间、频次和贡献'],['03','给分组','按人群分布或业务阈值组合'],['04','做验证','观察不同动作后的行为变化']];
  steps.forEach((a,i)=>{
    const x=76+i*294;
    text(s,`industry-rfm-num-${i}`,a[0],x,240,240,46,30,C.orange,true);
    text(s,`industry-rfm-title-${i}`,a[1],x,305,240,42,28,C.ink,true);
    text(s,`industry-rfm-body-${i}`,a[2],x,365,240,110,23,C.muted,false);
    if(i<3) line(s,x+246,292,1,C.line,120);
  });
  text(s,'industry-rfm-variation','常见扩展：加 T（购买周期）、C（品类），或把 M 换成毛利等目标变量。名称和阈值应按业务定义。',76,540,1120,82,23,C.orangeDark,true);
  notes(s,'16');
}
{
  const s=header('零售案例｜礼品篮品牌的季节性触达','GourmetGiftBaskets.com 根据购买节奏调整客户触达。',18,'RFM 专题');
  text(s,'retail-problem-label','业务问题',78,218,200,34,23,C.orange,true);
  text(s,'retail-problem','礼品篮销售集中于节日。团队希望避免平时向所有客户反复发短信，改为识别近期有复购机会的人群。',78,262,1090,70,25,C.ink,false);
  line(s,78,356,1090,C.line,1);
  metric(s,'邮件收入/收件人 环比','+42%',84,382,430,C.orange);
  metric(s,'短信收入/收件人 环比','+88%',666,382,430,C.navy);
  text(s,'retail-cadence','案例观察：约 90 天内仍有再次购买机会；此后常需等到圣诞节或首次购买周年。非第四季度优先触达 Champion、Recent，减少对 Loyal、Inactive 的短信。',82,502,1090,90,22,C.ink,false);
  text(s,'retail-caveat','边界：这是供应商披露的同期活动表现；同时优化了短信订阅与欢迎优惠，不能把全部增长归因于 RFM。',82,610,1090,46,18,C.muted,false);
  notes(s,'17','来源：Klaviyo 客户案例；公开披露数据及其归因限制按原文保留。');
}
{
  const s=header('RFM 如何计算','先计算每个原始指标，再分别排名，最后按业务规则解释组合。',19,'RFM 专题');
  const data=[['R｜最近','统计日 − 最近一次有效行为日期','天数越小，R 分越高'],['F｜频次','统计窗内的有效行为次数或活跃天数','原始值越大，F 分越高'],['M｜贡献','统计窗内的金额、积分或加权参与分','原始值越大，M 分越高']];
  data.forEach((d,i)=>{
    const y=220+i*112;
    text(s,`calc-name-${i}`,d[0],82,y,205,44,27,C.orange,true);
    text(s,`calc-formula-${i}`,d[1],310,y,515,48,25,C.ink,true);
    text(s,`calc-direction-${i}`,d[2],870,y,310,48,22,C.muted,false);
    line(s,82,y+74,1098,C.line,1);
  });
  text(s,'score-explanation','项目将 R、F、M 映射为 1–5 分，代表指定人群内的相对位置。大量并列值时，各档人数不保证正好相等。',82,566,1098,56,22,C.ink,false);
  text(s,'score-example','例：R/F/M = 2/3/5 是三个独立维度，不能把“235”当成单一分数；需再查原始行为。',82,622,1098,38,21,C.orangeDark,true);
  notes(s,'18');
}
{
  const s=header('本社区 RFM｜全员价值分层','统计日已加入的全体成员；观察近 90 天。',20,'RFM 专题');
  const rows=[
    ['核心','M ≥ 4 且 R ≥ 4','持续分享、互动与回访'],
    ['活跃','M ≥ 3 且 R ≥ 3','识别稳定兴趣与参与方式'],
    ['待唤醒','R ≤ 2 且（F ≥ 3 或 M ≥ 3）','了解近期停止参与的原因'],
    ['低活跃','R ≥ 3 且 M ≤ 2','补充互动与创作机会'],
    ['沉睡','其余成员','确认触达是否合适，检查数据覆盖'],
  ];
  text(s,'rfm-all-def','R = 距最近站内行为天数  ·  F = 有行为的天数  ·  M = 浏览 + 3×互动 + 10×发帖',82,208,1110,52,22,C.ink,true);
  rows.forEach((r,i)=>{
    const y=285+i*62;
    text(s,`all-group-${i}`,r[0],84,y,180,36,23,i<2?C.orange:C.ink,true);
    text(s,`all-rule-${i}`,r[1],292,y,380,36,22,C.ink,false);
    text(s,`all-action-${i}`,r[2],710,y,476,42,21,C.muted,false);
    line(s,82,y+45,1100,C.line,1);
  });
  text(s,'rfm-all-caveat','M 是项目设定的参与分，不是人民币或个人价值。分层变化可能由全员分布改变造成，复盘要同时查看原始行为。',82,616,1100,48,19,C.orangeDark,true);
  notes(s,'19');
}
{
  const s=header('本社区 RFM｜KOL 管理','只在近 12 个月积分前 N 名名单内进行比较，不能和全员分层直接比较。',21,'RFM 专题');
  columns(s,[
    {title:'评分范围',body:'R：距最近发帖、评论或登录的天数\n\nF：近 90 天三类行为的次数\n\nM：近 90 天主动积分 + 被动积分\n\n分别按名单内相对位置给 1–5 分。',size:22},
    {title:'分层与行动',body:'明星 KOL：无预警，平均分 ≥ 4\n维护持续分享和专业讨论\n\n稳定贡献者：无预警，平均分 ≥ 3\n保持现有节奏和议题\n\n成长潜力新人：近期贡献上升\n核实是否适合更多展示机会\n\n流失预警：先看具体下滑项和基线。',size:21},
  ],220,390,60,2);
  text(s,'kol-alert-footnote','预警默认比较最近 30 天与此前 90 天行为或积分日均；任一项下降超过 50% 可触发。实际阈值以运行配置为准。',72,632,1130,36,18,C.muted,false);
  notes(s,'20');
}
{
  const s=header('RFM 的价值与验证方式','把“谁近期需要什么支持”变成可检查的行动假设，而不是永久标签。',22,'RFM 专题');
  columns(s,[
    {title:'看结构',body:'追踪核心、活跃、待唤醒群体规模，明确值得进一步了解的变化。'},
    {title:'找机会',body:'对照浏览、互动与发帖，观察用户从消费内容走向讨论的路径。'},
    {title:'配动作',body:'先核实 KOL 预警，再按专业领域邀请答疑、共创或交流。'},
    {title:'做验证',body:'固定统计日、分母和观察窗口；比较回访、互动、发帖与 PV。需要判断增量时，使用可比群体或随机试验。'},
  ],230,345,30,4);
  text(s,'rfm-validity-caveat','RFM 描述已记录的行为，不能单独解释原因或证明因果。',72,620,1134,38,21,C.orangeDark,true);
  notes(s,'21');
}
{
  const s=header('零售行业与 RFM 应用场景','以下公司用于说明可借鉴的会员运营场景，不代表其公开确认内部算法为 RFM。',23,'RFM 专题');
  const dom=[
    ['1','瑞幸咖啡','高频消费 · 新品复购 · 沉睡唤回'],['2','山姆会员商店','会员活跃 · 续费价值 · 流失信号'],
    ['3','淘宝','大规模分群 · 复购 · 会员权益'],['4','天猫','大规模分群 · 复购 · 会员权益'],
    ['5','唯品会','会员价值层级 · 促销与复购'],['6','永辉超市','全渠道会员 · 到店与品类复购'],
    ['7','大润发','全渠道会员 · 到店与品类复购'],['8','名创优品','从一次体验到持续复购'],
  ];
  const over=[['1','H&M','生命周期分层 · 促销个性化'],['2','SEPHORA 丝芙兰','会员等级 · 美妆品类复购'],['3','Amazon','复购、推荐与流失召回'],['4','Under Armour 安德玛','DTC 用户分层 · 休眠激活']];
  async function companyColumn(list,x,y,w,label,prefix){
    text(s,`${prefix}-heading`,label,x,y,w,32,22,C.orange,true);
    for (const [i,item] of list.entries()) {
      const yy=y+40+i*49;
      const imageFile=`logo-${prefix}-${item[0]}.png`;
      const bytes=await fs.readFile(path.join(ASSET,imageFile));
      s.images.add({blob:new Uint8Array(bytes),contentType:'image/png',alt:`${item[1]} logo`,fit:'contain',position:{left:x,top:yy,width:32,height:32}});
      text(s,`${prefix}-name-${i}`,item[1],x+46,yy,w-49,24,18,C.ink,true);
      text(s,`${prefix}-scenario-${i}`,item[2],x+46,yy+22,w-49,23,16,C.muted,false);
    }
  }
  await companyColumn(dom,74,205,510,'国内零售','domestic');
  await companyColumn(over,680,205,520,'海外零售','overseas');
  text(s,'industry-rfm-caveat','便利店、茶饮、美妆、会员制商超、DTC 电商常用复购分层。模型可加入 T（周期）、C（品类）或毛利等业务变量。',74,654,1120,24,17,C.orangeDark,true);
  notes(s,'22');
}

// 24-26 operational tools
screenshotSlide('KOL 管理','看分层和预警，找到适合进一步支持与交流的专家。',24,'kol-1.png',[
  {title:'看群体',body:'明星、稳定贡献、成长潜力、流失预警等标签用于组织讨论。',h:82},
  {title:'先核实预警',body:'检查原始行为、观察窗口和近期变化，再联系或支持。',h:78},
  {title:'促专业交流',body:'结合领域和内容，邀请答疑、共创或专题讨论。',h:82},
],23);
screenshotSlide('积分排行榜','主动积分与被动积分从不同角度反映参与和内容反馈。',25,'points-1.png',[
  {title:'主动积分',body:'来自成员自己的行为，帮助观察主动参与。',h:66},
  {title:'被动积分',body:'来自内容或评论获得的反馈，可与浏览表现一起看。',h:72},
  {title:'注意范围',body:'权重可配置；历史已入账积分不随规则调整自动重算。',h:76},
],24);
screenshotSlide('增长闭环','把告警、热点内容和部门渗透转成任务跟踪与复盘。',26,'growth-1.png',[
  {title:'发现',body:'核实告警指标、时间和样本，明确真正需要关注的问题。',h:76},
  {title:'行动',body:'明确对象、负责人、目标、基线和观察窗口。',h:76},
  {title:'复盘',body:'对照执行过程与其他变化，决定下一轮动作。',h:76},
],25);

// 27-31 applied cases
screenshotSlide('案例 01｜用同类频道比较发现差距','对比分析｜统计期 2026-05-01 至 2026-10-27。',27,'case_compare-1.png',[
  {title:'观察到的差异',body:'半导体频道 PV 1,681；交付服务频道 PV 6,067。',h:88},
  {title:'下一步提问',body:'差异来自来源结构、内容供给、作者参与还是周期因素？',h:82},
  {title:'使用方式',body:'让团队分享可复用做法，再进入频道详情查证。',h:76},
],26);
screenshotSlide('案例 02｜从频道指标开始定位','AI 学习频道｜统计期 2026-05-01 至 2026-10-27。',28,'case_channel-1.png',[
  {title:'界面数据',body:'PV 4,909，环比 -7.9%；互动 142 次，互动率 2.9%。',h:86},
  {title:'分发线索',body:'自主入口曝光 / 点击 / 点击率：996 / 119 / 11.9%。',h:88},
  {title:'分析动作',body:'从来源和内容列表检查主要变化对象，再核实读者反馈。',h:82},
],27);
{
  const s=header('案例 02 续｜沿账号和内容继续下钻','以账号和内容明细定位贡献，再把线索转成运营讨论。',29);
  await image(s,'account-list','case_accounts-1.png',70,210,770,152,'频道账号表格，模拟数据');
  await image(s,'content-list','case_accounts-2.png',70,385,770,118,'频道内容明细表格，模拟数据');
  text(s,'account-45','个人账号-45',884,220,260,35,23,C.orange,true);
  text(s,'account-45-value','PV 739',884,260,250,45,30,C.ink,true);
  line(s,884,322,300,C.line,1);
  text(s,'account-33','个人账号-33',884,350,260,35,23,C.orange,true);
  text(s,'account-33-value','PV 536',884,390,250,45,30,C.ink,true);
  text(s,'accounts-next','继续查看内容表现与受众反馈，避免仅凭账号 PV 推断原因。',884,456,300,70,20,C.muted,false);
  notes(s,'28');
}
screenshotSlide('案例 03｜从新成员浏览走向参与','读者激活漏斗｜加入日期 2026-05-01 至 2026-10-27。',30,'case_readers-1.png',[
  {title:'加入社区',body:'89 人作为本次统计的加入成员。',h:66},
  {title:'7 天内首次浏览',body:'54 人，占加入人数 60.7%。',h:70},
  {title:'如何解读',body:'7 天首次互动 6 人；30 天首次发帖 14 人；第 2 周活跃 55 人。每一步独立统计，不是严格逐层转化。',h:118,size:20},
],29);
{
  const s=header('案例 04｜结合创作者表现与 KOL 预警','创作者排行和 KOL 管理使用不同时间窗口，作为互补线索。',31);
  await image(s,'creator-ranking','case_kol-1.png',70,214,790,132,'创作者排行界面，模拟数据');
  await image(s,'kol-list','case_kol-2.png',70,374,790,108,'KOL 排名和 RFM 分层界面，模拟数据');
  text(s,'creator-case-label','创作者排行',898,220,280,34,22,C.orange,true);
  text(s,'creator-case-value','员工-836\nPV 3,524 · 互动 97',898,258,290,76,25,C.ink,true);
  line(s,898,355,290,C.line,1);
  text(s,'kol-case-label','KOL 预警',898,379,280,34,22,C.orange,true);
  text(s,'kol-case-value','结合 R/F/M 与近 12 月积分，先看行为下降项，再核对原始数据。',898,420,290,105,20,C.ink,false);
  notes(s,'30');
}

// 32-34 reference and boundaries
{
  const s=header('常用指标速查｜浏览与入口','指标同名也可能使用不同分母，比较前先核对口径。',32,'指标字典');
  const rows=[
    ['PV / UV','PV 是浏览次数；UV 是去重浏览人数。','同一人多次浏览会增加 PV。'],
    ['入口曝光 / 点击率','点击率 = 入口点击 ÷ 入口曝光。','无曝光时比例为空；不同入口口径不同。'],
    ['内容点击率','内容在频道入口的点击 ÷ 这些入口曝光。','搜索、分享浏览不计入入口曝光。'],
    ['互动率','点赞、评论、收藏、转发次数 ÷ 内容 PV。','互动与浏览按发生日期汇总，并非逐次配对。'],
  ];
  rows.forEach((r,i)=>{
    const y=214+i*102;
    text(s,`glossary-name-${i}`,r[0],78,y,255,35,23,C.orange,true);
    text(s,`glossary-def-${i}`,r[1],356,y,520,51,22,C.ink,false);
    text(s,`glossary-caveat-${i}`,r[2],900,y,285,55,19,C.muted,false);
    line(s,78,y+72,1108,C.line,1);
  });
  notes(s,'31');
}
{
  const s=header('常用指标速查｜来源与集中度','比例用于理解结构；需要结合绝对量、统计对象和样本范围。',33,'指标字典');
  const rows=[
    ['自主分发占比','领域自主入口 PV ÷ 领域内容全部 PV。','是 PV 来源占比，不是点击率。'],
    ['综合依赖度','综合入口带来的领域内容 PV ÷ 领域内容全部 PV。','高低本身不代表好坏。'],
    ['头部集中度','PV 最高单篇内容 PV ÷ 所属对象总 PV。','不是创作者贡献的基尼系数。'],
    ['基尼系数','衡量创作者 PV 分布的不均衡程度。','越接近 1 越集中；结合头部作者数一起看。'],
  ];
  rows.forEach((r,i)=>{
    const y=214+i*102;
    text(s,`glossary2-name-${i}`,r[0],78,y,255,35,23,C.orange,true);
    text(s,`glossary2-def-${i}`,r[1],356,y,520,54,22,C.ink,false);
    text(s,`glossary2-caveat-${i}`,r[2],900,y,285,60,19,C.muted,false);
    line(s,78,y+72,1108,C.line,1);
  });
  notes(s,'31');
}
{
  const s=header('落地前要补齐的数据与协作机制','项目是模拟与验证参考环境，不是生产数据接入。',34);
  const steps=[
    ['01','核对数据与范围','模拟完成标记不等于真实埋点。'],
    ['02','建立指标字典','明确入口、内容、频道、人员、窗口和分母。'],
    ['03','补齐真实访问路径','需要外部来源、会话标识及事件顺序；30 分钟规则尚未接入。'],
    ['04','建立共同复盘','全站、综合频道、领域频道与专家运营共同提出假设和行动。'],
    ['05','尊重业务背景','排名、预警和行动前后变化都不能单独证明原因。'],
  ];
  steps.forEach((it,i)=>{
    const y=208+i*82;
    text(s,`limit-num-${i}`,it[0],80,y,54,36,24,C.orange,true);
    text(s,`limit-title-${i}`,it[1],152,y,266,36,23,C.ink,true);
    text(s,`limit-body-${i}`,it[2],440,y,742,44,21,C.muted,false);
    line(s,80,y+58,1102,C.line,1);
  });
  text(s,'close-line','用数据支持交流与改进，让优质内容更容易被发现，让专家愿意持续分享和讨论。',80,638,1100,38,22,C.orangeDark,true);
  notes(s,'32');
}

await fs.mkdir(RENDER,{recursive:true});
for (let i=0;i<P.slides.items.length;i++) {
  const slide=P.slides.items[i];
  const png=await P.export({slide,format:'png',scale:1});
  await fs.writeFile(path.join(RENDER,`slide-${String(i+1).padStart(2,'0')}.png`),new Uint8Array(await png.arrayBuffer()));
}
const blob=await PresentationFile.exportPptx(P);
await blob.save(DRAFT);
console.log(JSON.stringify({slides:P.slides.items.length,draft:DRAFT,rendered:RENDER,font:FONT},null,2));

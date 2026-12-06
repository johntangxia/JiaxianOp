import { chromium } from '/Users/redschapira/.cache/codex-runtimes/codex-primary-runtime/dependencies/node/node_modules/playwright/index.mjs';
const out='/Users/redschapira/JiaxianOp/tmp/pdfs/screens', base='http://localhost:8090';
const b=await chromium.launch({headless:true,executablePath:'/Applications/Google Chrome.app/Contents/MacOS/Google Chrome',args:['--no-sandbox']});
const p=await b.newPage({viewport:{width:1456,height:1000},deviceScaleFactor:1});
p.on('pageerror',e=>console.error('PAGEERROR',e.message));
async function open(path){await p.goto(base+path,{waitUntil:'domcontentloaded',timeout:30000});await p.waitForTimeout(1400);}
async function snap(name){await p.waitForTimeout(300);await p.screenshot({path:`${out}/${name}.png`,fullPage:true});const d=await p.evaluate(()=>({w:document.documentElement.scrollWidth,h:document.documentElement.scrollHeight,head:document.body.innerText.slice(0,90).replace(/\s+/g,' ')}));console.log(name,JSON.stringify(d));}
async function tab(label){const l=p.locator('.el-tabs__item').filter({hasText:label}).first();if(await l.count()){await l.click();await p.waitForTimeout(700);return true;}console.log('tab-missing',label);return false;}
// Readers: each top-level tab, full page.
await open('/readers'); await snap('readers_activity');
for(const [label,name] of [['留存同期群','readers_retention'],['激活漏斗','readers_funnel'],['读者分层与沉默读者','readers_segments']]){if(await tab(label))await snap(name);}
// Creators: every tab and one author detail.
await open('/creators'); await snap('creators_overview');
for(const [label,name] of [['创作者排行','creators_ranking'],['成长阶梯','creators_ladder'],['产出集中度','creators_concentration']]){if(await tab(label))await snap(name);}
const author=p.locator('.el-table__row').first(); if(await author.count()){await author.locator('td').nth(1).click().catch(()=>author.click());await p.waitForTimeout(700);if(p.url().includes('/bloggers/'))await snap('blogger_detail');else console.log('blogger-nav',p.url());}
// Users: all tabs, then user list and a user 360.
await open('/users'); await snap('users_lifecycle');
for(const [label,name] of [['价值分层','users_value'],['兴趣与跨领域','users_interests'],['用户列表','users_list']]){if(await tab(label))await snap(name);}
const user=p.locator('.el-table__row').first(); if(await user.count()){const before=p.url();await user.locator('td').nth(1).click().catch(()=>user.click());await p.waitForTimeout(700);if(p.url()!==before&&p.url().includes('/users/'))await snap('user_360');else console.log('user-nav',p.url());}
// Growth loop: all tabs.
await open('/growth'); await snap('growth_alerts');
for(const [label,name] of [['运营任务','growth_tasks'],['热点内容','growth_hot_contents'],['部门渗透','growth_departments']]){if(await tab(label))await snap(name);}
// Contest: both leaderboards.
await open('/contest');await snap('contest_domain');if(await tab('综合榜'))await snap('contest_composite');
// Detail pages: channel account drilldown and content drilldown.
await open('/channels/6?from=2026-05-01&to=2026-10-27');
const account=p.getByText('个人账号-45',{exact:true}).first();if(await account.count()){await account.click();await p.waitForTimeout(700);if(p.url().includes('/accounts/')){await snap('account_detail');const content=p.getByText(/内容\s*#\s*\d+/).first();if(await content.count()){await content.click();await p.waitForTimeout(700);if(p.url().includes('/contents/'))await snap('content_detail');else console.log('content-nav',p.url());}}else console.log('account-nav',p.url());}else console.log('account-row-missing');
// KOL author detail.
await open('/kol');const kol=p.locator('.el-table__row').first();if(await kol.count()){await kol.locator('td').nth(1).click().catch(()=>kol.click());await p.waitForTimeout(700);if(p.url().includes('/kol/'))await snap('kol_detail');else console.log('kol-nav',p.url());}
await b.close();

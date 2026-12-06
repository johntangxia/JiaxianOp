import { chromium } from '/Users/redschapira/.cache/codex-runtimes/codex-primary-runtime/dependencies/node/node_modules/playwright/index.mjs';
import fs from 'node:fs/promises';
const out='/Users/redschapira/JiaxianOp/tmp/pdfs/screens';
const base='http://localhost:8090';
const browser=await chromium.launch({headless:true,executablePath:'/Applications/Google Chrome.app/Contents/MacOS/Google Chrome',args:['--no-sandbox']});
const page=await browser.newPage({viewport:{width:1456,height:1000},deviceScaleFactor:1});
page.on('console',m=>{if(m.type()==='error') console.error('console',m.text())});
page.on('pageerror',e=>console.error('pageerror',e.message));
const targets=[
 ['overview','/'],['channels','/channels'],['channel_detail','/channels/6?from=2026-05-01&to=2026-10-27'],['visit_flow','/visit-flow'],['contest','/contest'],['compare','/compare?type=CHANNEL&ids=7,9,11,14&from=2026-05-01&to=2026-10-27'],['readers','/readers'],['creators','/creators'],['users','/users'],['growth','/growth'],['leaderboard','/leaderboard'],['kol','/kol']
];
for (const [name,path] of targets) {
 try {
  await page.goto(base+path,{waitUntil:'domcontentloaded',timeout:30000});
  await page.waitForTimeout(1800);
  await page.screenshot({path:`${out}/${name}.png`,fullPage:true});
  const meta=await page.evaluate(()=>({title:document.title,heading:document.querySelector('h1,h2,.page-title')?.textContent?.trim()||'',width:document.documentElement.scrollWidth,height:document.documentElement.scrollHeight,text:document.body.innerText.slice(0,220).replace(/\s+/g,' ')}));
  console.log(JSON.stringify({name,path,...meta}));
 } catch(e){ console.error(JSON.stringify({name,error:e.message})); }
}
await browser.close();

import fs from 'node:fs/promises';
import path from 'node:path';
import { pathToFileURL } from 'node:url';

const skillDir='/Users/redschapira/.codex/plugins/cache/openai-primary-runtime/presentations/26.1020.11618/skills/presentations';
const workspaceDir='/Users/redschapira/JiaxianOp';
const candidatePath=path.join(workspaceDir,'.codex-ppt-build/draft.pptx');
const finalPath=path.join(workspaceDir,'output/presentation/稼先社区运营分析平台_设计理念与应用指南_重新设计大字版.pptx');
const stagingDir=path.join(workspaceDir,'.codex-ppt-build/finalizer');
await fs.mkdir(stagingDir,{recursive:true});
await fs.mkdir(path.dirname(finalPath),{recursive:true});
const {finalizePresentation}=await import(pathToFileURL(path.join(skillDir,'container_tools/artifact_tool_utils.mjs')).href);
const result=await finalizePresentation({
  workspaceDir,candidatePath,finalPath,
  pythonExecutable:'/Users/redschapira/.cache/codex-runtimes/codex-primary-runtime/dependencies/python/bin/python3',
  integrityValidatorPath:path.join(skillDir,'container_tools/inspect_presentation_package_integrity.py'),
  layoutValidatorPath:path.join(skillDir,'container_tools/inspect_presentation_layout_geometry.py'),
  layoutArgs:['--expected-slide-size-emu','12192000,6858000','--validate-bullet-geometry','--validate-heading-fit'],
  explicitTotalSlideCount:34,
  requiredNativeTableOwnerSlides:[],
  requiredNativeChartOwnerSlides:[],
  fontPolicy:{basis:'user_request',families:['PingFang SC']},
  verifyArtifactToolImport:true,
  receiptPath:path.join(stagingDir,'稼先社区运营分析平台_设计理念与应用指南_重新设计大字版.validation.json'),
});
console.log(JSON.stringify(result,null,2));

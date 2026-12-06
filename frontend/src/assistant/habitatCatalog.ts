import type { XiaoJiaAction } from './types';

export type HabitatMotionStyle =
  | 'breeze'
  | 'shimmer'
  | 'petals'
  | 'sparks'
  | 'bubbles'
  | 'circuit'
  | 'cushion';

export interface PetHabitatSpec {
  /** Globally unique ID `<petId>.h<1..8>` — strictly exclusive per pet, zero cross-pet reuse. */
  id: string;
  petId: string;
  slot: number;
  name: string;
  imageUrl: string;
  motionStyle: HabitatMotionStyle;
  /** Ambient particle glyph for subtle 120Hz floating micro-motion (optional) */
  particleGlyph: string;
  /** Pet posture matched to this habitat's environment when attracting attention */
  matchedAction: XiaoJiaAction;
  /** Cozy habitat-aware flavor tag used in guided content introductions */
  sceneCue: string;
}

function makeHabitats(
  petId: string,
  defs: Array<[string, HabitatMotionStyle, string, XiaoJiaAction, string]>,
): PetHabitatSpec[] {
  return defs.map(([name, motionStyle, particleGlyph, matchedAction, sceneCue], idx) => ({
    id: `${petId}.h${idx + 1}`,
    petId,
    slot: idx + 1,
    name,
    imageUrl: `/xiaojia/habitats/${petId}/h${idx + 1}.webp`,
    motionStyle,
    particleGlyph,
    matchedAction,
    sceneCue,
  }));
}

/**
 * 8 Pets x 8 Exclusive 3D Micro-Habitats = 64 non-reusable habitats.
 * Every pet rotates strictly through its own 8 exclusive worlds without repeating.
 */
export const PET_HABITAT_CATALOG: Record<string, PetHabitatSpec[]> = {
  corgi: makeHabitats('corgi', [
    ['北欧原木软垫飘窗', 'cushion', '🐾', 'happy', '软垫铺好啦'],
    ['阳光野餐草垫', 'breeze', '🌼', 'happy', '野餐草坪就位'],
    ['暖橙丝绒圆狗窝', 'cushion', '✨', 'idle', '窝进狗窝啦'],
    ['木质小狗屋门廊', 'breeze', '🔔', 'idle', '门廊巡视中'],
    ['蜜糖格纹玩具毯', 'breeze', '🐾', 'happy', '小黄鸭陪看'],
    ['秋日公园红砖步道', 'petals', '🍁', 'think', '红砖步道复盘'],
    ['露营帆布暖灯甲板', 'shimmer', '✦', 'think', '提灯照重点'],
    ['晴空云朵木秋千', 'sparks', '✨', 'happy', '云朵高台俯瞰'],
  ]),
  panda: makeHabitats('panda', [
    ['竹篱青苔苹果草坪', 'breeze', '🍃', 'happy', '竹林草坪啃苹果'],
    ['溪畔鹅卵石竹泉台', 'shimmer', '💧', 'idle', '竹泉边静读'],
    ['手工藤编大竹篮窝', 'cushion', '🍃', 'happy', '竹篮软窝坐稳'],
    ['暖木独木桥竹笋台', 'breeze', '🌱', 'idle', '独木桥歇脚'],
    ['国风青瓦小亭檐', 'shimmer', '🏮', 'think', '亭檐下细看'],
    ['丰收果园红苹果箱', 'petals', '🍎', 'happy', '红苹果满筐'],
    ['雪松冬日暖绒茶垫', 'shimmer', '❄️', 'think', '热茶配干货'],
    ['晨雾山石苔藓观景台', 'breeze', '🍃', 'think', '晨雾观大盘'],
  ]),
  cat: makeHabitats('cat', [
    ['麻花针织流苏飘窗毯', 'breeze', '🎾', 'happy', '软毯拍网球'],
    ['剑麻猫抓柱羽毛台', 'breeze', '🪶', 'happy', '抓柱雷达锁定'],
    ['复古藤编薰衣草猫窝', 'petals', '💜', 'idle', '薰衣草窝打盹'],
    ['日落木窗台小鱼干碟', 'shimmer', '🐟', 'happy', '小鱼干加餐'],
    ['瓦楞纸猫抓小沙发', 'cushion', '🧶', 'idle', '猫抓沙发巡视'],
    ['星空天鹅绒弯月灯垫', 'sparks', '🌙', 'think', '月灯下细查'],
    ['法式雕花阳台铁艺架', 'petals', '🌸', 'idle', '阳台吹风看帖'],
    ['精装书堆暖光台灯角', 'shimmer', '✨', 'think', '书桌台灯研读'],
  ]),
  box_pura: makeHabitats('box_pura', [
    ['实木货运栈板红蜡封', 'breeze', '📦', 'happy', '木栈板拆箱'],
    ['滚轮传送带迷你驿站', 'circuit', '⚡', 'think', '扫码核验中'],
    ['瓦楞纸封箱工作台', 'breeze', '✂️', 'happy', '打包干货中'],
    ['港口集装箱微缩顶棚', 'shimmer', '⚓', 'think', '集装箱瞭望'],
    ['铝制手推车货板', 'shimmer', '📋', 'think', '面单核对完毕'],
    ['复古绿铁邮政信箱顶', 'breeze', '✉️', 'happy', '航空速递重点'],
    ['气泡膜充气软垫台', 'cushion', '🫧', 'happy', '气泡垫防震护航'],
    ['无人配送小车停机坪', 'circuit', '✦', 'think', '停机坪精准投递'],
  ]),
  pineapple: makeHabitats('pineapple', [
    ['热带暖沙贝壳小椰坪', 'breeze', '🐚', 'happy', '暖沙海滩蹦跳'],
    ['冲浪板沙滩遮阳伞台', 'breeze', '🏖️', 'happy', '冲浪板追热点'],
    ['冰镇果冻泳池浮排', 'bubbles', '🫧', 'happy', '浮排气泡满格'],
    ['热带水果木摊果汁台', 'shimmer', '🍍', 'happy', '鲜榨干货来啦'],
    ['珊瑚礁玻璃浅水台', 'shimmer', '⭐', 'think', '透视珊瑚细节'],
    ['棕榈树荫吊床鸡蛋花', 'petals', '🌼', 'idle', '吊床悠闲导读'],
    ['彩石海滨栈道小灯塔', 'shimmer', '✨', 'think', '灯塔指明重点'],
    ['龟背竹巨叶露珠露台', 'bubbles', '💧', 'happy', '雨林叶露清新'],
  ]),
  mint_mate: makeHabitats('mint_mate', [
    ['四叶草晨露星光绒坪', 'sparks', '✨', 'happy', '星光四叶草坪'],
    ['薄荷蘑菇树桩萤火台', 'sparks', '✦', 'happy', '萤火树桩发现'],
    ['晨露玻璃微景生态盖', 'shimmer', '💧', 'think', '生态缸细观'],
    ['蓝白运动跑道黄星台', 'breeze', '⭐', 'happy', '跑道冲刺热帖'],
    ['浅薄荷风铃水滴木檐', 'breeze', '💧', 'idle', '风铃轻响提示'],
    ['编织野餐草帽雏菊台', 'petals', '🌼', 'happy', '雏菊花环导读'],
    ['森系苔藓窗台浇水壶', 'breeze', '🌱', 'idle', '苔藓窗台慢读'],
    ['薄荷泡泡云星星糖台', 'bubbles', '🫧', 'happy', '星星糖灵感来啦'],
  ]),
  geek_pura: makeHabitats('geek_pura', [
    ['Apple 液态玻璃芯片台', 'circuit', '✦', 'think', '芯片台扫描完毕'],
    ['透明机械键盘键帽台', 'circuit', '⚡', 'happy', '键帽敲出结论'],
    ['碳纤维晶圆光波台', 'circuit', '✦', 'think', '晶圆级指标拆解'],
    ['铝制微服务器机柜顶', 'circuit', '•', 'think', '节点状态巡检'],
    ['蓝宝石光学棱镜台', 'shimmer', '✨', 'think', '棱镜折射洞察'],
    ['钛金属航天轨道甲板', 'sparks', '✦', 'happy', '轨道雷达锁定'],
    ['暗蓝全息网格晶体座', 'circuit', '✦', 'think', '全息建模完毕'],
    ['黑胡桃 MagSafe 拓展坞', 'shimmer', '⚡', 'idle', '桌面坞高效直连'],
  ]),
  cream_mate: makeHabitats('cream_mate', [
    ['奶油蕾丝珍珠云朵枕', 'cushion', '🌸', 'idle', '云朵枕软萌陪读'],
    ['法式马卡龙陶瓷茶盘', 'shimmer', '🎀', 'happy', '下午茶配干货'],
    ['樱花粉天鹅绒梳妆凳', 'petals', '🌸', 'idle', '丝绒凳温柔解读'],
    ['奶油羊羔毛香薰蜡烛垫', 'shimmer', '✨', 'idle', '暖烛柔光伴读'],
    ['蕾丝花边水彩画架台', 'sparks', '⭐', 'happy', '调色盘提炼灵感'],
    ['糖果针织毛线篮丝带', 'cushion', '🎀', 'happy', '针织篮收好重点'],
    ['梦幻陶瓷浴缸珠光泡台', 'bubbles', '🫧', 'happy', '珠光泡泡好轻盈'],
    ['柔粉羽毛云端秋千台', 'sparks', '✨', 'happy', '云端秋千轻飘飘'],
  ]),
};

export function getPetHabitats(petId: string): PetHabitatSpec[] {
  return PET_HABITAT_CATALOG[petId] ?? PET_HABITAT_CATALOG.corgi;
}

/**
 * Non-repeating exclusive deck rotator for a single pet's 8 habitats.
 * Guarantees each visit uses a fresh habitat from that pet's exclusive 8-set.
 */
export class PetHabitatDeck {
  private orderMap = new Map<string, number[]>();
  private lastIdMap = new Map<string, string>();

  nextFor(petId: string): PetHabitatSpec {
    const list = getPetHabitats(petId);
    let queue = this.orderMap.get(petId);
    if (!queue || queue.length === 0) {
      queue = list.map((_, i) => i);
      // Avoid repeating the exact same habitat across cycle boundaries
      const lastId = this.lastIdMap.get(petId);
      if (lastId && list[queue[0]]?.id === lastId && queue.length > 1) {
        const first = queue.shift()!;
        queue.push(first);
      }
      this.orderMap.set(petId, queue);
    }
    const idx = queue.shift()!;
    const picked = list[idx];
    this.lastIdMap.set(petId, picked.id);
    return picked;
  }

  reset(petId?: string) {
    if (petId) {
      this.orderMap.delete(petId);
      this.lastIdMap.delete(petId);
    } else {
      this.orderMap.clear();
      this.lastIdMap.clear();
    }
  }
}

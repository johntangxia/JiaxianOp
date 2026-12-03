import type { InjectionKey, Ref } from 'vue';
import type { CommunityChannel } from '../api/community';

export const communityCatalogKey: InjectionKey<Ref<CommunityChannel[]>> = Symbol('community channels');

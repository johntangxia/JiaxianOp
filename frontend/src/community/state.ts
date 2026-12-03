import { shallowRef } from 'vue';
import { communityViewer, type CommunityViewer } from '../api/community';

export const viewer = shallowRef<CommunityViewer | null>(null);
let loading: Promise<CommunityViewer> | undefined;

export function loadCommunityViewer() {
  if (!loading) {
    loading = communityViewer().then(result => {
      viewer.value = result;
      return result;
    }).finally(() => { loading = undefined; });
  }
  return loading;
}

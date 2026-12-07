import type { RouteRecordRaw } from 'vue-router';

export const communityRoutes: RouteRecordRaw = {
  path: '/community',
  component: () => import('../views/community/CommunityShell.vue'),
  meta: { community: true },
  children: [
    { path: '', name: 'community-home', component: () => import('../views/community/CommunityFeedView.vue') },
    { path: 'channels/:key', name: 'community-channel', component: () => import('../views/community/CommunityFeedView.vue') },
    { path: 'directory', name: 'community-directory', component: () => import('../views/community/CommunityDirectoryView.vue') },
    { path: 'contents/:id', name: 'community-content', component: () => import('../views/community/CommunityContentView.vue') },
    { path: 'search', name: 'community-search', component: () => import('../views/community/CommunityFeedView.vue') },
    { path: 'publish', name: 'community-publish', component: () => import('../views/community/CommunityComposeView.vue') },
    { path: 'me', name: 'community-profile', component: () => import('../views/community/CommunityProfileView.vue') },
    { path: 'warroom', redirect: '/warroom' },
    { path: 'dikw', redirect: '/dikw' },
    { path: 'ops-radar', redirect: '/ops-radar' },
    { path: 'security-center', redirect: '/admin/security-center' },
  ],
};

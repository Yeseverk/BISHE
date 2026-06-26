import { CATEGORIES, PROJECTS, type ProjectItem } from './catalog';

export type CaseItem = ProjectItem;

export const ALL_CASES = PROJECTS;
export const HOME_CASES = PROJECTS.slice(0, 3);
export const CASE_CATEGORIES = CATEGORIES;

import {collect} from '../../lib/events.js';
// Receives the audience events of the pages (see lib/events.js). POST only: any other method gets 405.
export const onRequestPost = (context) => collect(context);

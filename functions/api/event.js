import {collect} from '../../lib/events.js';
// Receives the events of Cloudflare Zaraz (see lib/events.js). POST only: any other method gets 405.
export const onRequestPost = (context) => collect(context);

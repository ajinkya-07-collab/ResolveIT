import { copyFile, mkdir } from 'node:fs/promises';
const output = 'src/main/resources/static/assets';
await mkdir(output, { recursive: true });
await copyFile('node_modules/chart.js/dist/chart.umd.js', output + '/chart.umd.js');
await copyFile('node_modules/chart.js/LICENSE.md', output + '/chart-LICENSE.txt');
await copyFile('node_modules/lucide-static/LICENSE', output + '/lucide-LICENSE.txt');
for (const icon of ['life-buoy','layout-dashboard','ticket','users','layers','bell','user-round','chart-no-axes-column','menu','log-out','arrow-right','plus','circle-check','clock-3','shield-check','headphones','inbox','search']) {
  await copyFile('node_modules/lucide-static/icons/' + icon + '.svg', output + '/' + icon + '.svg');
}

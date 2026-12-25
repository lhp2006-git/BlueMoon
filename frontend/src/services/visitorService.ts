import { apiClient } from '@/services/apiClient';
export interface VisitorEvent { type: 'CHECK_IN'|'CHECK_OUT'; occurredAt: string; staffName: string }
export interface VisitorRegistration { id:number; code:string; visitorName:string; apartmentId:number; apartmentCode:string; buildingName:string; status:string; expectedArrival:string; expectedDeparture:string|null; events:VisitorEvent[] }
const data=<T,>(p:Promise<{data:{data:T}}>)=>p.then(r=>r.data.data);
export const visitorService={
 list:(code?:string,apartmentId?:number)=>data<VisitorRegistration[]>(apiClient.get('/api/visitor-registrations',{params:{code:code||undefined,apartmentId:apartmentId||undefined}})),
 create:(payload:{visitorName:string;apartmentId:number;expectedArrival:string;expectedDeparture?:string})=>data<VisitorRegistration>(apiClient.post('/api/visitor-registrations',payload)),
 status:(id:number,status:'APPROVED'|'CANCELLED')=>data<VisitorRegistration>(apiClient.patch(`/api/visitor-registrations/${id}/status`,{status})),
 event:(id:number,type:'check-in'|'check-out')=>data<VisitorRegistration>(apiClient.post(`/api/visitor-registrations/${id}/${type}`)),
};
